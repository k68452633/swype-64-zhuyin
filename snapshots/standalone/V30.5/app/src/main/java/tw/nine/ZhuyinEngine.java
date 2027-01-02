package tw.nine;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

final class ZhuyinEngine {
    static final String[] GROUPS = {
        "ㄈㄌㄡㄖ", "ㄅㄉㄚ", "ㄍㄐㄞㄧ", "ㄓㄗㄢㄦ", "ㄆㄊㄛ",
        "ㄎㄑㄟㄨ", "ㄔㄘㄣ", "ㄇㄋㄜㄝ", "ㄏㄒㄠㄩ", "ㄕㄙㄤㄥ"
    };
    static final String TONES = "ˉˊˇˋ˙";
    static final int MAX_INPUT = 36;
    static final int MAX_CANDIDATES = 48;

    static final class Choice {
        final String word; String word(){return word;}
        final String reading; String reading(){return reading;}
        final int consumed; int consumed(){return consumed;}
        Choice(String word, String reading, int consumed){this.word=word;this.reading=reading;this.consumed=consumed;}
    }
    private static final class Entry {
        final String word;
        final String reading;
        final int score; int score(){return score;}
        Entry(String word, String reading, int score){this.word=word;this.reading=reading;this.score=score;}
    }
    private PhraseModel phrases;
    void setPhraseModel(PhraseModel p){phrases=p;}
    private static final int WIDTH=12;
    private static final class Path {
        final String word, reading;
        final int score;
        Path(String word,String reading,int score){this.word=word;this.reading=reading;this.score=score;}
    }
    // Keep several distinct written prefixes instead of discarding all but one.
    private static final class Beam {
        final Path[] paths = new Path[WIDTH];
        int size;
        void extend(Path prev,Entry entry,int score) {
            if(size==WIDTH&&score<=paths[size-1].score)return;
            String word=prev.word.isEmpty()?entry.word:prev.word+entry.word;
            int index=0;
            while(index<size&&paths[index].score>=score){
                if(paths[index].word.equals(word))return;
                index++;
            }
            int last=index;
            while(last<size&&!paths[last].word.equals(word))last++;
            if(last==size&&size<WIDTH)size++;
            last=Math.min(last,WIDTH-1);
            if(last>index)System.arraycopy(paths,index,paths,index+1,last-index);
            String reading=prev.reading.isEmpty()?entry.reading:prev.reading+" "+entry.reading;
            paths[index]=new Path(word,reading,score);
        }
    }
    private final Map<String, List<Entry>> entriesByCode = new HashMap<>();
    private final Map<String, List<Entry>> personalByCode = new HashMap<>();
    private final Map<String, List<Entry>> syllablesByPrefix = new HashMap<>();

    ZhuyinEngine(Reader source) throws IOException {
        try (BufferedReader lines = new BufferedReader(source)) {
            String line;
            while ((line = lines.readLine()) != null) {
                String[] columns = line.split("\t", 3);
                Entry entry = new Entry(columns[0], columns[2], Integer.parseInt(columns[1]));
                String code = codeOf(entry.reading);
                entriesByCode.computeIfAbsent(code, unused -> new ArrayList<>()).add(entry);
                if (!entry.reading.contains(" ")) {
                    for (int length = 1; length < code.length(); length++) {
                        syllablesByPrefix.computeIfAbsent(code.substring(0, length),
                                unused -> new ArrayList<>()).add(entry);
                    }
                }
            }
        }
        Comparator<Entry> rank = Comparator.comparingInt(Entry::score).reversed();
        entriesByCode.values().forEach(entries -> entries.sort(rank));
        syllablesByPrefix.values().forEach(entries -> entries.sort(rank));
    }

    void setPersonalEntries(List<PersonalDictionary.Entry> entries) {
        personalByCode.clear();
        for (PersonalDictionary.Entry entry : entries) {
            if(LatinTerms.literal(entry)||ExcludedHan.contains(entry.word()))continue;
            personalByCode.computeIfAbsent(codeOf(entry.reading()), unused -> new ArrayList<>())
                    .add(new Entry(entry.word(), entry.reading(), 0));
        }
    }

    // Include less frequent readings that may not have made the 48-word bar.
    // Look up at most three prefix buckets, never scan the complete lexicon per tap.
    List<String> readings(String input,List<Choice> choices) {
        if(input.isEmpty()||!Reading.locked(input).isEmpty())return Collections.emptyList();
        int a=Reading.start(input),b=Reading.end(input,a);
        String part=input.substring(a,b);
        boolean toned=b<input.length();
        char mark=toned?input.charAt(b):0;
        LinkedHashSet<String> result=new LinkedHashSet<>();
        for(Choice c:choices){
            if(c.consumed()!=input.length())continue;
            int pos=0;
            for(String syllable:c.reading().split(" ")){
                if(pos==a){offer(result,syllable,part,mark);break;}
                pos+=syllable.length()-1;
                if(pos<input.length()&&Reading.boundary(input.charAt(pos)))pos++;
                if(pos>a)break;
            }
        }
        for(int n=Math.min(3,part.length());n>0;n--){
            String code=part.substring(0,n);
            addSyllables(result,personalByCode.get(code),part,mark);
            addSyllables(result,entriesByCode.get(code),part,mark);
        }
        return new ArrayList<>(result);
    }
    private static void addSyllables(LinkedHashSet<String> out,List<Entry> entries,String part,char tone){
        if(entries!=null)for(Entry e:entries)if(e.reading.indexOf(' ')<0)offer(out,e.reading,part,tone);
    }
    private static void offer(LinkedHashSet<String> out,String syllable,String part,char mark) {
        int n=syllable.length()-1;
        if(n<1||n>part.length()||n>3)return;
        if(mark!=0&&n==part.length()&&TONES.indexOf(mark)>=0&&syllable.charAt(n)!='1'+TONES.indexOf(mark))return;
        for(int j=0;j<n;j++)if(part.charAt(j)!=digitOf(syllable.charAt(j)))return;
        out.add(syllable.substring(0,n));
    }

    List<Choice> suggest(String input) {
        if (input.isEmpty() || input.length() > MAX_INPUT) return Collections.emptyList();

        StringBuilder code = new StringBuilder();
        int[] offsets = new int[input.length() + 1];
        for (int pos = 0; pos < input.length(); pos++) {
            char token = input.charAt(pos);
            if (Reading.boundary(token)) {
                offsets[code.length()] = pos + 1;
            } else {
                code.append(digitOf(token));
                offsets[code.length()] = pos + 1;
            }
        }
        if (code.length() == 0) return Collections.emptyList();

        String digits = code.toString();
        LinkedHashMap<String, Choice> results = new LinkedHashMap<>();
        collect(results, personalByCode.get(digits), input, input.length(), false, MAX_CANDIDATES);
        Beam beam=decode(digits,offsets,input);
        if(beam.size>0&&digits.length()>=4&&phrases!=null){
            Path best=beam.paths[0];
            if(best.word.length()>=3&&best.word.length()<=6&&phrases.suffix(best.word)>=190&&results.size()<MAX_CANDIDATES){
                // Leave the leading frequent exact match in place on ambiguous short codes.
                List<Entry> direct=entriesByCode.get(digits);
                if(direct!=null&&!direct.isEmpty()&&direct.get(0).score>=750)
                    collect(results,direct,input,input.length(),false,1);
                if(results.size()<MAX_CANDIDATES)add(results,best.word,best.reading,input.length());
                // Also surface comparable strong phrase alternatives on 4-key codes (e.g. 再一次 alongside 在一次).
                if(digits.length()==4){
                    for(int i=1;i<Math.min(3,beam.size)&&results.size()<MAX_CANDIDATES;i++){
                        Path alt=beam.paths[i];
                        if(alt.word.length()>=3&&phrases.suffix(alt.word)>=190&&best.score-alt.score<=155)
                            add(results,alt.word,alt.reading,input.length());
                    }
                }
            }
        }
        collect(results, entriesByCode.get(digits), input, input.length(), false, 20);
        if(beam.size>0&&results.size()<MAX_CANDIDATES){
            Path best=beam.paths[0];
            add(results,best.word,best.reading,input.length());
            if(digits.length()>=5){
                // Show a few comparable full readings without burying selectable prefixes.
                for(int i=1;i<Math.min(3,beam.size)&&results.size()<MAX_CANDIDATES;i++){
                    Path alt=beam.paths[i];
                    if(best.score-alt.score<=155)add(results,alt.word,alt.reading,input.length());
                }
            }
        }

        if (code.length() <= 2 && !Reading.boundary(input.charAt(input.length() - 1))) {
            collect(results, syllablesByPrefix.get(digits), input, input.length(), true, 8);
        }

        collect(results, entriesByCode.get(digits), input, input.length(), false, 34);
        for (int end = Math.min(code.length() - 1, 12);
                end >= 1 && results.size() < MAX_CANDIDATES; end--) {
            String prefixCode = digits.substring(0, end);
            String prefixInput = input.substring(0, offsets[end]);
            collect(results, personalByCode.get(prefixCode), prefixInput, offsets[end], false, 6);
            collect(results, entriesByCode.get(prefixCode), prefixInput, offsets[end], false, end <= 3 ? 12 : 6);
        }
        return new ArrayList<>(results.values());
    }

    // Avoid doing additional work on every key. Keep the bar ranking (including
    // partial matches) and append all other full matches only when requested.
    List<Choice> expanded(String input, List<Choice> bar) {
        LinkedHashMap<String,Choice> result = new LinkedHashMap<>();
        for (Choice c : bar) add(result,c.word,c.reading,c.consumed);
        StringBuilder code = new StringBuilder();
        for (int i=0; i<input.length(); i++) {
            char ch = input.charAt(i);
            if (!Reading.boundary(ch)) code.append(digitOf(ch));
        }
        String digits = code.toString();
        more(result,personalByCode.get(digits),input);
        more(result,entriesByCode.get(digits),input);
        return new ArrayList<>(result.values());
    }

    // Only the expanded picker needs all matching first characters. Keep this
    // work out of the per-key ranking path and do not split a locked syllable.
    List<Choice> expandedForPick(String input, List<Choice> bar) {
        List<Choice> full = expanded(input,bar);
        LinkedHashMap<String,Choice> result = new LinkedHashMap<>();
        for (Choice c : full) add(result,c.word,c.reading,c.consumed);
        int length=0;
        while(length<input.length() && length<3 && !Reading.boundary(input.charAt(length)))length++;
        for(int n=length;n>0;n--){
            int end=n;
            if(end<input.length()&&Reading.boundary(input.charAt(end)))end++;
            if(end>=input.length())continue;
            String head=input.substring(0,end);
            StringBuilder code=new StringBuilder();
            for(int j=0;j<n;j++)code.append(digitOf(input.charAt(j)));
            String digits=code.toString();
            singles(result,personalByCode.get(digits),head);
            singles(result,entriesByCode.get(digits),head);
        }
        return new ArrayList<>(result.values());
    }
    private static void singles(Map<String,Choice> result,List<Entry> entries,String head){
        if(entries==null)return;
        for(Entry e:entries)if(e.reading.indexOf(' ')<0 && matches(head,e.reading,false))
            add(result,e.word,e.reading,head.length());
    }
    boolean isPersonal(Choice c){
        if(personalByCode.isEmpty())return false;
        List<Entry> entries=personalByCode.get(codeOf(c.reading));
        if(entries!=null)for(Entry e:entries)
            if(e.word.equals(c.word)&&e.reading.equals(c.reading))return true;
        return false;
    }
    boolean inLexicon(Choice c){
        List<Entry> entries=entriesByCode.get(codeOf(c.reading));
        if(entries!=null)for(Entry e:entries)
            if(e.word.equals(c.word)&&e.reading.equals(c.reading))return true;
        return false;
    }

    private static void more(Map<String,Choice> result, List<Entry> entries, String input) {
        if (entries == null) return;
        for (Entry e : entries)
            if (matches(input,e.reading,false)) add(result,e.word,e.reading,input.length());
    }

    private Beam decode(String code,int[] offsets,String input){
        int n=code.length();
        Beam[] beams=new Beam[n+1];
        for(int i=0;i<=n;i++)beams[i]=new Beam();
        beams[0].paths[0]=new Path("","",0);beams[0].size=1;
        for(int start=0;start<n;start++){
            Beam prefix=beams[start];
            if(prefix.size==0)continue;
            for(int end=start+1;end<=Math.min(n,start+24);end++){
                String digits=code.substring(start,end);
                List<Entry> standard=entriesByCode.get(digits);
                List<Entry> custom=personalByCode.get(digits);
                if(standard==null&&custom==null)continue;
                String part=input.substring(offsets[start],offsets[end]);
                if(custom!=null)extend(prefix,beams[end],part,custom,true);
                if(standard!=null)extend(prefix,beams[end],part,standard,false);
            }
        }
        // A complete phrase is stronger evidence than two overlapping fragments.
        Beam last=beams[n];
        if(phrases!=null&&n>=4&&n<=18&&last.size>1){
            for(int i=0;i<last.size;i++){
                Path a=last.paths[i];
                if(a.word.length()<3||a.word.length()>6)continue;
                int support=phrases.suffix(a.word);
                if(support<190)continue;
                int score=a.score+Math.min(245,support);
                int at=i;
                while(at>0&&last.paths[at-1].score<score){
                    last.paths[at]=last.paths[at-1];at--;
                }
                last.paths[at]=new Path(a.word,a.reading,score);
            }
        }
        return last;
    }

    private void extend(Beam prefix,Beam dest,String part,List<Entry> entries,boolean custom){
        int singles=0,words=0,checked=0;
        // Exact tones or a pinned syllable may be deep in a bucket. Do not
        // truncate the search until at least one matching entry was seen.
        for(Entry e:entries){
            if((singles>=10&&words>=10)||(++checked>72&&singles+words>=10))break;
            if(e.word.length()>1?words>=10:singles>=10)continue;
            if(!matches(part,e.reading,false))continue;
            int length=e.word.codePointCount(0,e.word.length());
            // Log frequency with a per-token cost. A longer spelling of the same
            // keys must not win simply for containing more characters.
            if(length>1)words++;else singles++;
            int frequency=e.score;
            if(phrases!=null&&length>=2&&frequency<700)
                frequency=Math.max(frequency,Math.min(700,phrases.suffix(e.word)*7));
            int score=custom?-190:frequency-1550+165*Math.min(3,length-1);
            for(int i=0;i<prefix.size;i++){
                Path prev=prefix.paths[i];
                int total=prev.score+score;
                if(phrases!=null&&!prev.word.isEmpty())total+=phrases.join(prev.word,e.word);
                dest.extend(prev,e,total);
            }

        }
    }

    private static void collect(Map<String, Choice> results, List<Entry> entries, String input,
                                int consumed, boolean prefix, int limit) {
        if (entries == null) return;
        int added = 0;
        for (Entry entry : entries) {
            if (results.size() >= MAX_CANDIDATES) break;
            if (matches(input, entry.reading, prefix)
                    && add(results, entry.word, entry.reading, consumed)
                    && ++added >= limit) break;
        }
    }

    private static boolean add(Map<String, Choice> results, String word, String reading, int consumed) {
        return results.putIfAbsent(word + "\t" + consumed, new Choice(word, reading, consumed)) == null;
    }

    static boolean matches(String input, String reading, boolean prefix) {
        int offset = 0;
        for (int i = 0; i < reading.length(); i++) {
            char expected = reading.charAt(i);
            if (expected == ' ') continue;
            if (expected >= '1' && expected <= '5') {
                if (offset < input.length() && Reading.boundary(input.charAt(offset))) {
                    char mark=input.charAt(offset++);
                    if (TONES.indexOf(mark)>=0 && mark != TONES.charAt(expected-'1')) return false;
                } else if (offset>0 && Reading.literal(input.charAt(offset-1))) {
                    // Literal keys are private to a locked syllable. Never split it.
                    return false;
                }
            } else {
                if (offset == input.length()) return prefix;
                char actual = input.charAt(offset++);
                if (actual != expected && actual != digitOf(expected)) return false;
            }
        }
        return offset == input.length();
    }

    static String symbolsForSingleKey(CharSequence input) {
        if (input.length() != 1) return "";
        char token = input.charAt(0);
        return token >= '0' && token <= '9' ? GROUPS[token - '0'] : "";
    }

    static String displayReading(String reading) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < reading.length(); i++) {
            char c = reading.charAt(i);
            if (c < '1' || c > '5') result.append(c);
            else if (c != '1') result.append(TONES.charAt(c - '1'));
        }
        return result.toString();
    }

    private static String codeOf(String reading) {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < reading.length(); i++) {
            char digit = digitOf(reading.charAt(i));
            if (digit != 0 && (reading.charAt(i) < '0' || reading.charAt(i) > '9')) {
                code.append(digit);
            }
        }
        return code.toString();
    }

    static char digitOf(char symbol) {
        if (symbol >= '0' && symbol <= '9') return symbol;
        for (int i = 0; i < GROUPS.length; i++) {
            if (GROUPS[i].indexOf(symbol) >= 0) return (char) ('0' + i);
        }
        return 0;
    }
}
