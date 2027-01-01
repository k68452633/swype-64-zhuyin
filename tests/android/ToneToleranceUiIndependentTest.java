package tw.nine;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Looper;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.io.*;
import org.junit.*;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.robolectric.Shadows.shadowOf;

/** Round 3: independently exercise settings, actual composing span, candidate click,
 * old views, protected editor, learning and backup under both supported SDK images. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk={33,35},qualifiers="zh-rTW-w360dp-h840dp-xxhdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class ToneToleranceUiIndependentTest {
    private static View findText(View root,String text){
        if(root instanceof TextView&&text.contentEquals(((TextView)root).getText()))return root;
        if(root instanceof ViewGroup){
            ViewGroup g=(ViewGroup)root;
            for(int i=0;i<g.getChildCount();i++){View v=findText(g.getChildAt(i),text);if(v!=null)return v;}
        }
        return null;
    }
    private static View findDesc(View root,String desc){
        if(root.getContentDescription()!=null&&desc.contentEquals(root.getContentDescription()))return root;
        if(root instanceof ViewGroup){
            ViewGroup g=(ViewGroup)root;
            for(int i=0;i<g.getChildCount();i++){View v=findDesc(g.getChildAt(i),desc);if(v!=null)return v;}
        }
        return null;
    }
    private static ZhuyinEngine.Choice correction(){
        for(ZhuyinEngine.Choice c:Local.choices)if(c.corrected)return c;
        fail("expected a corrected candidate for "+Local.input);return null;
    }
    private static boolean hasCorrected(){
        for(ZhuyinEngine.Choice c:Local.choices)if(c.corrected)return true;
        return false;
    }
    private static void inject(String keys){for(char ch:keys.toCharArray())Local.append(String.valueOf(ch));}
    private static void begin(AndroidBoardTest.Service service,EditText editor,String prefix,int type,int opts) {
        service.info=new EditorInfo();
        service.info.inputType=type;
        service.info.imeOptions=opts;
        service.info.packageName="tw.nine.independent";
        editor.setInputType(type);
        editor.setText(prefix);editor.setSelection(prefix.length());
        service.ic=editor.onCreateInputConnection(service.info);
        // Ensure flags not overwritten by EditText's reflection into the EditorInfo.
        service.info.inputType=type;service.info.imeOptions=opts;
        service.onStartInputView(service.info,false);
        shadowOf(Looper.getMainLooper()).idle();
    }

    @Test public void thirdRound()throws Exception{
        Activity host=Robolectric.buildActivity(Status.class).setup().get();
        SharedPreferences pref=host.getSharedPreferences(Pulse.PREF,Context.MODE_PRIVATE);
        pref.edit().remove("toneTolerance").apply();
        Options options=Robolectric.buildActivity(Options.class).setup().get();
        View settings=options.getWindow().getDecorView();
        Switch toggle=(Switch)findText(settings,"智慧聲調容錯");
        assertNotNull("new toggle missing",toggle);
        assertTrue("default on switch",toggle.isChecked());
        assertTrue(Pulse.toneTolerance);
        assertNotNull("new preview missing",findText(settings,"開心雲朵"));
        assertNull("old preview remained",findText(settings,"國立殯儀館"));
        toggle.performClick();assertFalse(Pulse.toneTolerance);
        assertFalse(pref.getBoolean("toneTolerance",true));
        FullBackup.Data off=FullBackup.capture(host);
        ByteArrayOutputStream output=new ByteArrayOutputStream();FullBackup.write(output,off);
        FullBackup.Data offFromDisk=FullBackup.read(new ByteArrayInputStream(output.toByteArray()));
        toggle.performClick();assertTrue(Pulse.toneTolerance);
        FullBackup.Data on=FullBackup.capture(host);
        FullBackup.restore(host,offFromDisk);Pulse.load(host);
        assertFalse("backup did not restore OFF",Pulse.toneTolerance);
        FullBackup.restore(host,on);Pulse.load(host);
        assertTrue("backup did not restore ON",Pulse.toneTolerance);
        AndroidBoardTest.Service service=Robolectric.buildService(AndroidBoardTest.Service.class).create().get();
        View root=service.onCreateInputView();
        host.setContentView(root);
        EditText editor=new EditText(host);
        begin(service,editor,"保留你",InputType.TYPE_CLASS_TEXT,0);
        for(int i=0;i<500&&Local.engine==null;i++){Thread.sleep(20);shadowOf(Looper.getMainLooper()).idle();}
        assertNotNull(Local.engine);
        assertTrue(Local.toneToleranceAllowed());

        // This represents the pending invalid syllable after typing extra keys
        // or backspacing. Its tone must stay as entered, not silently repaired.
        inject("ㄐㄧ˙");
        assertEquals("ㄐㄧ˙",Local.input);
        assertEquals("保留你ㄐㄧ˙",editor.getText().toString());
        assertFalse("invalid tone should not become selectable",Local.toneOptions.contains("˙"));
        assertTrue("rescue expected",hasCorrected());
        ZhuyinEngine.Choice rescue=correction();
        assertEquals(Local.input.length(),rescue.consumed);
        assertTrue("visible corrected choice must be labelled",rescue.caption().contains("≈"));
        assertTrue(rescue.description().contains("聲調容錯"));
        View candidate=findDesc(Bar.current,rescue.description());
        assertNotNull("candidate not actually rendered",candidate);
        assertTrue(candidate instanceof TextView);
        assertEquals(rescue.caption(),((TextView)candidate).getText().toString());
        assertFalse("flush selected correction automatically",Local.flush());
        assertFalse("space flush selected correction automatically",Local.flush(true));
        Local.enter();assertEquals(0,service.actions);
        assertEquals("ㄐㄧ˙",Local.input);
        assertEquals("保留你ㄐㄧ˙",editor.getText().toString());

        // Explicit tap changes text, but must not train the wrong tone.
        long before=Learning.get(host).sequence;
        long beforeAuto=AutoPhrases.get(host).snapshot().sequence;
        candidate.performClick();
        assertEquals("保留你"+rescue.word,editor.getText().toString());
        assertEquals("",Local.input);
        assertEquals("wrong tone learned",before,Learning.get(host).sequence);
        assertEquals("wrong tone recorded in auto-phrase store",beforeAuto,AutoPhrases.get(host).snapshot().sequence);
        View undo=findDesc(Bar.current,"復原選字");assertNotNull("no undo for manual correction",undo);
        undo.performClick();
        assertEquals("ㄐㄧ˙",Local.input);
        assertEquals("保留你ㄐㄧ˙",editor.getText().toString());
        assertTrue(hasCorrected());

        // Tolerance off removes suggestions immediately on refresh and makes
        // detached old candidate clicks harmless.
        View stale=findDesc(Bar.current,correction().description());assertNotNull(stale);
        toggle.performClick();assertFalse(Pulse.toneTolerance);Local.update();
        assertFalse(hasCorrected());assertTrue(Local.choices.isEmpty());
        stale.performClick();assertEquals("ㄐㄧ˙",Local.input);
        assertEquals("保留你ㄐㄧ˙",editor.getText().toString());
        Local.delete();assertNotEquals("ㄐㄧ˙",Local.input);
        assertFalse(hasCorrected());
        Local.clearComposition();assertEquals("保留你",editor.getText().toString());
        toggle.performClick();assertTrue(Pulse.toneTolerance);

        // A real repeated-key path with valid but wrong tone, not an artificial
        // typo-only injection: choose the two syllables, then the fourth tone.
        String[] keys={"7","2"};
        begin(service,editor,"",InputType.TYPE_CLASS_TEXT,0);
        for(String k:keys)Local.append(k);Local.chooseReading("ㄋㄧ");Local.setTone('ˇ');
        Local.append("8");Local.append("8");Local.chooseReading("ㄏㄠ");Local.setTone('ˋ');
        assertEquals("ㄋㄧˇㄏㄠˋ",Local.input);
        assertTrue("normal candidates should include a tolerated phrase",hasCorrected());
        // "好" is polyphonic: ㄏㄠˋ is a legal dictionary reading.
        // The strict beam already offers 你好; it must not be duplicated.
        int nihao=0;boolean nihaoStrict=false, nihaowoman=false;
        for(ZhuyinEngine.Choice c:Local.choices){
            if(c.word.equals("你好")&&c.consumed==Local.input.length()){nihao++;nihaoStrict|=!c.corrected;}
            if(c.word.equals("妳好")&&c.corrected)nihaowoman=true;
        }
        assertEquals("polyphonic 你好 must remain one exact full result",1,nihao);
        assertTrue("legal alternative pronunciation of 你好 is exact",nihaoStrict);
        assertTrue("妳好 appears as marked tolerance",nihaowoman);
        assertEquals("ㄋㄧˇ_ㄏㄠˋ",editor.getText().toString());
        Local.clearComposition();

        // Common monophonic phrase (verified in the real lexicon): Taiwan.
        // ㄨㄢˊ is a legitimate competing syllable, so this is a reachable
        // wrong-tone UI path, but 台灣 is only legal with ㄨㄢˉ.
        begin(service,editor,"我在",InputType.TYPE_CLASS_TEXT,0);
        Local.append("4");Local.append("2");Local.chooseReading("ㄊㄞ");Local.setTone('ˊ');
        Local.append("5");Local.append("3");Local.chooseReading("ㄨㄢ");Local.setTone('ˊ');
        assertEquals("ㄊㄞˊㄨㄢˊ",Local.input);
        assertFalse(Local.engine.suggest(Local.input).stream().anyMatch(c->c.word.equals("台灣")&&c.consumed==Local.input.length()));
        ZhuyinEngine.Choice taiwan=Local.choices.stream().filter(c->c.word.equals("台灣")&&c.corrected).findFirst().orElseThrow(AssertionError::new);
        assertEquals("我在ㄊㄞˊ_ㄨㄢˊ",editor.getText().toString());
        View taiwanButton=findDesc(Bar.current,taiwan.description());assertNotNull(taiwanButton);
        taiwanButton.performClick();assertEquals("我在台灣",editor.getText().toString());assertEquals("",Local.input);

        // Protected no-learning/no-suggestions fields must not tolerate, even
        // if unresolved phonetics have been restored directly.
        for(int i=0;i<3;i++){
            int type=i==0?InputType.TYPE_CLASS_TEXT:
                i==1?InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS:
                InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD;
            int opts=i==0?EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING:0;
            begin(service,editor,"原文",type,opts);
            assertFalse("protected editor allowed tolerance "+i,Local.toneToleranceAllowed());
            Local.input="ㄐㄧ˙";Local.update();
            assertFalse("protected editor got correction "+i,hasCorrected());
            // Old corrected candidate cannot bypass the field guard.
            Local.select(rescue);
            assertEquals("ㄐㄧ˙",Local.input);
            if(i==2)assertEquals("原文",editor.getText().toString());
            else {Local.clearComposition();assertEquals("原文",editor.getText().toString());}
        }
        System.out.println("INDEPENDENT ROUND 3 PASS: Android SDK "+Build.VERSION.SDK_INT+
                " UI toggle persistence+backup, actual composing, corrected label, Enter/Space guard, explicit pick+undo, no wrong-tone learning, stale click, natural typo, protected editors");
    }
}
