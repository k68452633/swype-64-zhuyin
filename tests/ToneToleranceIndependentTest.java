package tw.nine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Independent QA: round 1 small deterministic lexicon, round 2 real lexicon and performance.
 *  The oracle does not call ZhuyinEngine.matches or the tolerant decoder. */
public final class ToneToleranceIndependentTest {
    private static final String TONES = "ˉˊˇˋ˙";
    private static int reviewed, corrected, fullRescues;
    private static void check(boolean pass, String message) {
        if (!pass) throw new AssertionError(message);
    }
    private static String id(ZhuyinEngine.Choice c) { return c.word + "\t" + c.consumed; }
    private static List<String> signature(List<ZhuyinEngine.Choice> choices) {
        List<String> sig=new ArrayList<>();
        for(ZhuyinEngine.Choice c:choices)
            sig.add(id(c)+"\t"+c.reading+"\t"+c.corrected);
        return sig;
    }
    private static boolean boundary(char ch) {return ch=='|'||ch=='~'||TONES.indexOf(ch)>=0;}
    private static boolean literal(char ch) {return ch>='ㄅ'&&ch<='ㄩ';}
    private static int toneDistance(String keys, String reading) {
        int offset=0, distance=0;
        for (int p=0;p<reading.length();p++) {
            char expected=reading.charAt(p);
            if(expected==' ')continue;
            if(expected>='1'&&expected<='5') {
                if(offset<keys.length()&&boundary(keys.charAt(offset))) {
                    char actual=keys.charAt(offset++);
                    if(TONES.indexOf(actual)>=0&&actual!=TONES.charAt(expected-'1'))distance++;
                } else if(offset>0&&literal(keys.charAt(offset-1)))return -1;
            }else{
                if(offset==keys.length())return -1;
                char actual=keys.charAt(offset++);
                if(actual!=expected&&actual!=ZhuyinEngine.digitOf(expected))return -1;
            }
        }
        return offset==keys.length()?distance:-1;
    }
    private static List<ZhuyinEngine.Choice> validate(ZhuyinEngine e,String input,List<ZhuyinEngine.Choice> strict) {
        List<String> before=signature(strict);
        List<ZhuyinEngine.Choice> result=e.suggestTolerant(input,strict);
        check(before.equals(signature(strict)),"strict input list mutated: "+input);
        check(result.size()<=ZhuyinEngine.MAX_CANDIDATES,"candidate cap: "+input);
        Set<String> seen=new HashSet<>();
        Map<String,Integer> strictOrder=new HashMap<>();
        List<String> full=new ArrayList<>();
        for(int i=0;i<strict.size();i++) {
            ZhuyinEngine.Choice c=strict.get(i);
            check(!c.corrected,"strict result flagged: "+input);
            strictOrder.put(id(c),i);
            if(c.consumed==input.length())full.add(id(c));
        }
        int prev=-1, correctionCount=0, firstCorrection=-1;
        List<String> normals=new ArrayList<>();
        for(int i=0;i<result.size();i++) {
            ZhuyinEngine.Choice c=result.get(i);
            check(seen.add(id(c)),"duplicate word / length: "+input+" "+id(c));
            check(c.consumed>0 && c.consumed<=input.length(),"bad consumed: "+input+" "+id(c));
            if(c.corrected){
                if(firstCorrection<0)firstCorrection=i;
                correctionCount++;
                check(c.consumed==input.length(),"partial tolerant result: "+input+" "+id(c));
                check(toneDistance(input,c.reading)==1,"tolerant not exactly one explicit tone change: "+input+" -> "+c.reading);
                check(!strictOrder.containsKey(id(c)),"corrected item shadows strict item: "+input+" "+id(c));
                if(!full.isEmpty())check(c.word.codePointCount(0,c.word.length())>1,"single-character alternative despite exact full: "+input);
            }else{
                Integer order=strictOrder.get(id(c));
                check(order!=null&&order>prev,"strict ordering/membership modified: "+input+" "+id(c));
                prev=order;normals.add(id(c));
            }
        }
        check(correctionCount<=6,"more than 6 tolerated candidates: "+input);
        if(firstCorrection>=0) {
            int required=Math.min(3,full.size());
            for(int n=0;n<required;n++){
                boolean earlier=false;
                for(int i=0;i<firstCorrection;i++)if(full.get(n).equals(id(result.get(i))))earlier=true;
                check(earlier,"corrected displaced required strict full entry "+full.get(n)+": "+input);
            }
            if(full.isEmpty())fullRescues++;
            corrected+=correctionCount;
        }
        // Exact choices are retained except legitimate capacity truncation.
        check(normals.size()>=Math.min(strict.size(),ZhuyinEngine.MAX_CANDIDATES-correctionCount),
              "strict choices lost without capacity pressure: "+input);
        reviewed++;
        return result;
    }
    private static List<ZhuyinEngine.Choice> checkInput(ZhuyinEngine e,String input){
        List<ZhuyinEngine.Choice> strict=e.suggest(input);
        List<String> saved=signature(strict);
        List<ZhuyinEngine.Choice> result=validate(e,input,strict);
        check(saved.equals(signature(e.suggest(input))),"strict decoder polluted: "+input);
        return result;
    }
    private static boolean has(List<ZhuyinEngine.Choice> choices,String word,boolean tolerated){
        for(ZhuyinEngine.Choice c:choices)if(c.word.equals(word)&&c.corrected==tolerated)return true;
        return false;
    }
    private static boolean anyCorrected(List<ZhuyinEngine.Choice> choices){
        for(ZhuyinEngine.Choice c:choices)if(c.corrected)return true;
        return false;
    }
    private static ZhuyinEngine tiny()throws Exception {
        String fixture=
            "你\t900\tㄋㄧ3\n"+
            "尼\t999\tㄋㄧ2\n"+
            "好\t910\tㄏㄠ3\n"+
            "號\t990\tㄏㄠ4\n"+
            "你好\t600\tㄋㄧ3 ㄏㄠ3\n"+
            "妳好\t500\tㄋㄧ3 ㄏㄠ3\n"+
            "擬好\t400\tㄋㄧ3 ㄏㄠ3\n"+
            "你號\t9999\tㄋㄧ3 ㄏㄠ4\n"+
            "尼好\t9998\tㄋㄧ2 ㄏㄠ3\n"+
            "尼號\t99999\tㄋㄧ2 ㄏㄠ4\n"+
            "你小\t99999\tㄋㄧ3 ㄒㄧㄠ3\n"+
            "你孝\t99999\tㄋㄧ3 ㄒㄠ4\n"+
            "吉\t900\tㄐㄧ2\n"+
            "雞\t950\tㄐㄧ1\n"+
            "媽\t950\tㄇㄚ1\n"+
            "媽雞\t880\tㄇㄚ1 ㄐㄧ1\n"+
            "媽吉\t860\tㄇㄚ1 ㄐㄧ2\n";
        return new ZhuyinEngine(new StringReader(fixture));
    }
    private static void round1() throws Exception {
        reviewed=corrected=fullRescues=0;
        ZhuyinEngine e=tiny();
        String strictPhrase="ㄋㄧˇㄏㄠˇ";
        List<ZhuyinEngine.Choice> first=checkInput(e,strictPhrase);
        check(has(first,"你好",false)&&has(first,"妳好",false)&&has(first,"擬好",false),"exact phrase inventory missing");
        check(has(first,"你號",true)&&has(first,"尼好",true),"one-tone alternatives missing");
        check(!has(first,"尼號",true),"two-tone alternative admitted");
        check(!has(first,"你孝",true)&&!has(first,"你小",true),"locked letters changed");
        check(has(checkInput(e,"72ˇ88ˇ"),"你號",true),"nine-key correction missing");
        check(anyCorrected(checkInput(e,"ㄐㄧ˙")),"no-single-candidate rescue missing");
        check(anyCorrected(checkInput(e,"ㄇㄚˉㄐㄧ˙")),"no-full-phrase rescue missing");
        check(!anyCorrected(checkInput(e,"ㄋㄧˇ")),"normal single syllable flooded by corrections");
        for(String noTone:Arrays.asList("","72","7288","ㄋㄧ|ㄏㄠ|","ㄋㄧ~ㄏㄠ|","8888888888888888888888888888888888888")){
            List<ZhuyinEngine.Choice> strict=e.suggest(noTone);
            check(signature(strict).equals(signature(checkInput(e,noTone))),"no explicit tone or out-of-bound changed result: "+noTone);
        }
        checkInput(e,"ㄋㄧ|ㄏㄠˇ");checkInput(e,"ㄋㄧ~ㄏㄠˇ");
        // Explicit personal and learned phrases sharing the same reading must
        // retain their rank. A wrong-tone personal option is not exact.
        e.setPersonalEntries(Arrays.asList(PersonalDictionary.entry("私人精確","ㄋㄧˇ ㄏㄠˇ"),
                PersonalDictionary.entry("私人容錯","ㄋㄧˊ ㄏㄠˇ")));
        e.setAutoEntries(Collections.singletonList(PersonalDictionary.entry("自動精確","ㄋㄧˇ ㄏㄠˇ")));
        List<ZhuyinEngine.Choice> personal=checkInput(e,strictPhrase);
        check(personal.get(0).word.equals("私人精確")&&!personal.get(0).corrected,"personal exact first lost");
        check(has(personal,"自動精確",false),"auto exact lost");
        checkInput(e,"ㄋㄧˇㄏㄠ˙");
        // Tone rail for impossible light tone stays strictly filtered; strict
        // API called with the deliberately corrected current list must not
        // claim that correction makes a tone available.
        String invalid="ㄐㄧ˙";
        String strictTones=e.availableTones(invalid,2,e.suggest(invalid));
        check(strictTones.equals("ˉˊ"),"unexpected tiny strict tones "+strictTones);
        String tolerantTones=e.availableTones(invalid,2,checkInput(e,invalid));
        check(tolerantTones.equals(strictTones),"tone rail polluted: "+tolerantTones);
        // Long input / cap.
        checkInput(e,"72ˇ88ˇ72ˇ88ˇ72ˇ88ˇ72ˇ88ˇ72ˇ88ˇ72ˇ88ˇ");
        System.out.println("INDEPENDENT ROUND 1 PASS: "+reviewed+" input cases, "+corrected+
             " validated corrected candidates, "+fullRescues+" no-full-candidate rescues; deterministic ranking, locking, wildcard, personal, auto, cap, strict rail");
    }

    private static String keys(String reading,boolean locked) {
        StringBuilder b=new StringBuilder();
        for(char c:reading.toCharArray()){
            if(c==' ')continue;
            if(c>='1'&&c<='5')b.append(TONES.charAt(c-'1'));
            else b.append(locked?c:ZhuyinEngine.digitOf(c));
        }
        return b.toString();
    }
    private static String corrupt(String input,int which,int shift){
        int count=0;for(int i=0;i<input.length();i++)if(TONES.indexOf(input.charAt(i))>=0){
            if(count++==which)return input.substring(0,i)+TONES.charAt((TONES.indexOf(input.charAt(i))+shift)%5)+input.substring(i+1);
        }
        throw new AssertionError("bad corruption: "+input);
    }
    private static long ms(long nanos){return nanos/1_000_000L;}
    private static long percentile(List<Long> samples,int pct){
        Collections.sort(samples);return samples.get((samples.size()-1)*pct/100);
    }
    private static void round2()throws Exception {
        reviewed=corrected=fullRescues=0;
        String path="app/src/main/assets/lexicon.tsv";
        ZhuyinEngine e=new ZhuyinEngine(new InputStreamReader(new FileInputStream(path),StandardCharsets.UTF_8));
        e.setPhraseModel(new PhraseModel(new FileInputStream("app/src/main/assets/phrases23.bin")));
        TreeSet<String> readingSet=new TreeSet<>();
        List<String> multi=new ArrayList<>();
        try(BufferedReader r=new BufferedReader(new InputStreamReader(new FileInputStream(path),StandardCharsets.UTF_8))){
            String line;while((line=r.readLine())!=null){
                String[] p=line.split("\t",3);
                int n=p[2].split(" ").length;
                if(n==1)readingSet.add(p[2]);
                if(n>=2&&n<=4&&p[1].matches("[0-9]+")&&Integer.parseInt(p[1])>=500&&keys(p[2],false).length()<=36)multi.add(line);
            }
        }
        Random random=new Random(0x746f6e65L);
        List<String> single=new ArrayList<>(readingSet);
        Collections.shuffle(single,random);
        Collections.shuffle(multi,random);
        List<Long> strictTimes=new ArrayList<>(), tolerantTimes=new ArrayList<>();
        int targetVisible=0,corruptTargets=0;
        // Deterministic coverage of distinct readings and one wrong tone,
        // alternating locked and numeric group sequences. Also compare actual
        // tone availability with and without tolerance on each single.
        for(int i=0;i<Math.min(100,single.size());i++){
            String r=single.get(i),input=keys(r,true);
            List<ZhuyinEngine.Choice> exact=checkInput(e,input);
            check(!exact.isEmpty()&&!anyCorrected(exact),"exact single changed: "+input);
            String wrong=corrupt(input,0,1+random.nextInt(4));
            List<ZhuyinEngine.Choice> strict=e.suggest(wrong),result=validate(e,wrong,strict);
            check(e.availableTones(wrong,wrong.length()-1,result).equals(
                    e.availableTones(wrong,wrong.length()-1,strict)),"real tone rail polluted: "+wrong);
        }
        for(int i=0;i<Math.min(180,multi.size());i++){
            String[] p=multi.get(i).split("\t",3);
            String input=keys(p[2],i%2==0),wrong=corrupt(input,random.nextInt(p[2].split(" ").length),1+random.nextInt(4));
            long t=System.nanoTime();
            List<ZhuyinEngine.Choice> strict=e.suggest(wrong);
            strictTimes.add(System.nanoTime()-t);
            t=System.nanoTime();List<ZhuyinEngine.Choice> result=e.suggestTolerant(wrong,strict);
            tolerantTimes.add(System.nanoTime()-t);
            validate(e,wrong,strict);
            for(ZhuyinEngine.Choice c:result)if(c.corrected&&c.word.equals(p[0])){targetVisible++;break;}
            corruptTargets++;
        }
        // Repeated ambiguous long input at the exact cap.
        for(String max:Arrays.asList("72ˇ88ˇ72ˇ88ˇ72ˇ88ˇ72ˇ88ˇ72ˇ88ˇ72ˇ88ˇ","ㄓㄨㄤˉㄓㄨㄤˉㄓㄨㄤˉㄓㄨㄤˉㄓㄨㄤˉㄓㄨㄤˉㄓㄨㄤˉㄓㄨㄤˉㄓㄨㄤˉ")){
            check(max.length()==36,"max fixture wrong");
            long t=System.nanoTime();checkInput(e,max);long elapsed=System.nanoTime()-t;
            System.out.println("cap-length input checked in "+ms(elapsed)+" ms");
            check(ms(elapsed)<3000,"36-symbol tolerance path blocks for >3 s");
        }
        check(corrected>0&&fullRescues>0,"real corpus no useful corrections/rescues");
        check(targetVisible>0,"no original words recovered in real corpus");
        long strictP95=ms(percentile(strictTimes,95)), toleranceP95=ms(percentile(tolerantTimes,95));
        check(toleranceP95<500,"tolerance p95 query overhead > 500 ms: "+toleranceP95);
        System.out.println("INDEPENDENT ROUND 2 PASS: "+reviewed+" real input cases, "+corrected+
                " corrected candidates, "+fullRescues+" no-full rescues; recovered target "+targetVisible+"/"+corruptTargets+
                " mutated lexicon words (top 6 cap); strict p95 "+strictP95+" ms, tolerance additional p95 "+toleranceP95+" ms (JVM)");
    }
    public static void main(String[] args)throws Exception{
        if(args.length==0||args[0].equals("1"))round1();
        if(args.length==0||args[0].equals("2"))round2();
    }
}
