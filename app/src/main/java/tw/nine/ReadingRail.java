package tw.nine;
import android.content.Context;
import android.util.*;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.*;
import android.graphics.Canvas;
import android.graphics.Rect;

// Occupies exactly the original punctuation column's three-row container.
public final class ReadingRail extends ScrollView {
    final LinearLayout column;
    View punctuation;
    int previous;
    boolean replaced;
    private View reveal;
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        super.onLayout(changed,l,t,r,b);
        if(reveal!=null){
            // Keep the active tone visible on short keyboards and at large sizes.
            int top=reveal.getTop(),bottom=reveal.getBottom();
            if(top<getScrollY())scrollTo(0,top);
            else if(bottom>getScrollY()+getHeight())scrollTo(0,bottom-getHeight());
            reveal=null;
        }
    }
    public ReadingRail(Context c,AttributeSet a){
        super(c,a);
        setFillViewport(true);
        setVerticalScrollBarEnabled(false);
        setHorizontalScrollBarEnabled(false);
        setOverScrollMode(OVER_SCROLL_NEVER);
        setBackgroundColor(Theme.railBg(c));
        column=new RailLines(c);
        column.setOrientation(LinearLayout.VERTICAL);
        addView(column,new FrameLayout.LayoutParams(-1,-2));
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        ViewGroup parent=(ViewGroup)getParent();
        int i=parent.indexOfChild(this)+1;
        if(i<parent.getChildCount()){
            punctuation=parent.getChildAt(i);
            Local.rails.add(this);
            render();
        }
    }
    @Override protected void onDetachedFromWindow(){
        Local.rails.remove(this);
        restore();
        punctuation=null;
        super.onDetachedFromWindow();
    }
    void restore(){
        if(replaced&&punctuation!=null)punctuation.setVisibility(previous);
        replaced=false;
        setVisibility(GONE);
        reveal=null;column.removeAllViews();
    }
    // Bopomofo tone marks are accents positioned high above the normal text
    // baseline. Center their actual painted bounds, not the font line box.
    static final class ToneView extends TextView {
        private final Rect ink=new Rect();
        ToneView(Context c){super(c);}
        float inkShift(){
            String mark=getText().toString();
            if(mark.isEmpty()||getLayout()==null||getBaseline()<0)return 0;
            getPaint().getTextBounds(mark,0,mark.length(),ink);
            if(ink.isEmpty())return 0;
            return getHeight()/2f-(getBaseline()+(ink.top+ink.bottom)/2f);
        }
        @Override protected void onDraw(Canvas canvas){
            int saved=canvas.save();
            canvas.translate(0,inkShift());
            super.onDraw(canvas);
            canvas.restoreToCount(saved);
        }
    }
    private void item(String title,String describe,boolean selected,boolean tone,Runnable action){
        TextView t=tone?new ToneView(getContext()):new TextView(getContext());
        t.setGravity(Gravity.CENTER);t.setIncludeFontPadding(!tone);
        int side=Local.dp(getContext(),4);
        t.setPadding(side,0,side,0);
        t.setText(title);t.setContentDescription(describe);
        t.setMaxLines(1);
        Context c=getContext();
        t.setTextColor(selected?0xffffffff:Theme.railItemInk(c));
        t.setSelected(selected);
        t.setAutoSizeTextTypeUniformWithConfiguration(8,tone?Pulse.toneDp:Pulse.readingDp,1,TypedValue.COMPLEX_UNIT_DIP);
        StateListDrawable bg=new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_pressed},new ColorDrawable(Theme.railPressedBg(c)));
        bg.addState(new int[]{},new ColorDrawable(selected?Theme.railSelectedBg(c):Theme.railItemBg(c)));
        t.setBackground(bg);
        t.setOnClickListener(v->action.run());
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,Local.dp(getContext(),tone?Math.max(31,Math.round(Pulse.toneDp*1.3f)):47),1f);
        p.bottomMargin=1;
        column.addView(t,p);
        if(selected)reveal=t;
    }
    void render(){
        if(punctuation==null)return;
        String s=Local.input;
        if(!Local.enabled||Local.alpha||s.isEmpty()){restore();return;}
        if(!replaced)previous=punctuation.getVisibility();
        replaced=true;punctuation.setVisibility(GONE);
        setVisibility(VISIBLE);reveal=null;column.removeAllViews();scrollTo(0,0);
        if(!Local.readings.isEmpty()){
            for(String sound:Local.readings){
                item(sound,"選讀音 "+sound,false,false,()->{
                    if(Local.input.equals(s))Local.chooseReading(sound);
                });
            }
        }
        // Keep tones reachable with a vertical swipe even without a reading lock.
        if(!Local.readings.isEmpty()&&!Local.toneOptions.isEmpty()){
            View divider=new View(getContext());
            divider.setBackgroundColor(Theme.railDivider(getContext()));
            column.addView(divider,-1,Local.dp(getContext(),1));
        }
        {
            int b=Local.toneIndex();
            String[] names={"一聲","二聲","三聲","四聲","輕聲"};
            for(int i=0;i<5;i++){
                char mark=ZhuyinEngine.TONES.charAt(i);
                if(Local.toneOptions.indexOf(mark)<0)continue;
                item(String.valueOf(mark),names[i],b<s.length()&&s.charAt(b)==mark,true,()->{
                    if(Local.input.equals(s))Local.setTone(mark);
                });
            }
        }
    }
}
