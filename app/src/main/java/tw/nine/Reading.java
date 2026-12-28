package tw.nine;

// The digits stay ambiguous until the user selects a syllable. A locked
// syllable uses literal Bopomofo followed by a wildcard or a specific tone.
// These tokens never leave the local composer.
final class Reading {
    static final char ANY='|', CLOSED='~';
    static boolean boundary(char c){return c==ANY || c==CLOSED || ZhuyinEngine.TONES.indexOf(c)>=0;}
    static boolean literal(char c){return c>='ㄅ'&&c<='ㄩ';}
    static int start(String s){
        int wild=s.indexOf(ANY);
        int end=wild>=0?wild:s.length();
        if(wild<0&&end>0&&boundary(s.charAt(end-1)))end--;
        while(end>0&&!boundary(s.charAt(end-1)))end--;
        return end;
    }
    static int end(String s,int a){
        while(a<s.length()&&!boundary(s.charAt(a)))a++;
        return a;
    }
    static String locked(String s){
        int a=start(s),b=end(s,a);
        return b>a&&b<s.length()&&literal(s.charAt(a))?s.substring(a,b):"";
    }
    static String choose(String s,String syllable){
        int a=start(s),b=a+syllable.length();
        if(syllable.isEmpty()||syllable.length()>3||b>end(s,a)||!locked(s).isEmpty())return s;
        for(int i=0;i<syllable.length();i++){
            char c=syllable.charAt(i),key=s.charAt(a+i);
            if(!literal(c)||(key!=c&&key!=ZhuyinEngine.digitOf(c)))return s;
        }
        boolean marked=b<s.length()&&boundary(s.charAt(b));
        if(!marked&&s.length()>=ZhuyinEngine.MAX_INPUT)return s;
        return s.substring(0,a)+syllable+(marked?"":String.valueOf(ANY))+s.substring(b);
    }
    static int toneIndex(String s){
        return end(s,start(s));
    }
    static String tone(String s,int b,char tone){
        if(s.isEmpty()||ZhuyinEngine.TONES.indexOf(tone)<0)return s;
        if(b<0||b>s.length()||(b<s.length()&&!boundary(s.charAt(b))))return s;
        if(b==s.length()&&b>=ZhuyinEngine.MAX_INPUT)return s;
        return s.substring(0,b)+tone+(b<s.length()?s.substring(b+1):"");
    }
    static String unlock(String s){
        if(locked(s).isEmpty())return s;
        int a=start(s),b=end(s,a);
        StringBuilder buf=new StringBuilder(s.substring(0,a));
        for(int i=a;i<b;i++)buf.append(ZhuyinEngine.digitOf(s.charAt(i)));
        return buf.append(s.substring(b+1)).toString();
    }
    static String append(String s,String token){
        if(s.length()>=ZhuyinEngine.MAX_INPUT)return s;
        return s.replace(ANY,CLOSED)+token;
    }
    static String erase(String s){
        if(s.isEmpty())return s;
        int last=s.length()-1;
        if(s.charAt(last)==ANY||s.charAt(last)==CLOSED)return unlock(s);
        if(last>0&&boundary(s.charAt(last))&&literal(s.charAt(last-1)))return s.substring(0,last)+ANY;
        return s.substring(0,last);
    }
}
