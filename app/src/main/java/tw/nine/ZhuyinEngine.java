package tw.nine;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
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
        final boolean corrected;
        Choice(String word, String reading, int consumed){this(word,reading,consumed,false);}
        Choice(String word, String reading, int consumed,boolean corrected){this.word=word;this.reading=reading;this.consumed=consumed;this.corrected=corrected;}
        String caption(){return corrected?word+"≈":word;}
        String description(){return word+" "+displayReading(reading)+(corrected?"，聲調容錯":"");}
    }
    private static final class Entry {
        final String word;
        final String reading;
        final int score; int score(){return score;}
        Entry(String word, String reading, int score){this.word=word;this.reading=reading;this.score=score;}
    }
    private PhraseModel phrases;
    void setPhraseModel(PhraseModel p){phrases=p;}
    private static final int WIDTH=18;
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
    private final Map<String, List<Entry>> autoByCode = new HashMap<>();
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

    void setAutoEntries(List<PersonalDictionary.Entry> entries){
        autoByCode.clear();
        for(PersonalDictionary.Entry e:entries){
            if(LatinTerms.literal(e)||ExcludedHan.contains(e.word()))continue;
            autoByCode.computeIfAbsent(codeOf(e.reading()),unused->new ArrayList<>()).add(new Entry(e.word(),e.reading(),920));
        }
    }
    boolean isAuto(Choice c){
        List<Entry> entries=autoByCode.get(codeOf(c.reading));
        if(entries!=null)for(Entry e:entries)if(e.word.equals(c.word)&&e.reading.equals(c.reading))return true;
        return false;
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
            if(c.corrected||c.consumed()!=input.length())continue;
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

    // A tone is useful only when a candidate consumes the tone marker, rather
    // than merely offering a prefix from before that syllable.
    String availableTones(String input,int index,List<Choice> current) {
        if(input.isEmpty()||index<0||index>input.length())return "";
        StringBuilder valid=new StringBuilder(5);
        for(char tone:TONES.toCharArray()){
            String variant=Reading.tone(input,index,tone);
            if(index>=variant.length()||variant.charAt(index)!=tone)continue;
            List<Choice> candidates=variant.equals(input)?current:suggest(variant);
            for(Choice c:candidates)if(!c.corrected&&c.consumed()>index){
                valid.append(tone);break;
            }
        }
        return valid.toString();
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
        collect(results, autoByCode.get(digits), input, input.length(), false, MAX_CANDIDATES);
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
                for(int i=1;i<Math.min(5,beam.size)&&results.size()<MAX_CANDIDATES;i++){
                    Path alt=beam.paths[i];
                    if(best.score-alt.score<=180)add(results,alt.word,alt.reading,input.length());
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

    // Exactly one explicitly entered tone may disagree. All other symbols and
    // syllable boundaries keep the strict matching rules. No edit to the input.
    static int toneErrors(String input,String reading) {
        int offset=0,errors=0;
        for(int i=0;i<reading.length();i++){
            char expected=reading.charAt(i);
            if(expected==' ')continue;
            if(expected>='1'&&expected<='5'){
                if(offset<input.length()&&Reading.boundary(input.charAt(offset))){
                    char mark=input.charAt(offset++);
                    if(TONES.indexOf(mark)>=0&&mark!=TONES.charAt(expected-'1')&&++errors>1)return -1;
                }else if(offset>0&&Reading.literal(input.charAt(offset-1)))return -1;
            }else{
                if(offset==input.length())return -1;
                char actual=input.charAt(offset++);
                if(actual!=expected&&actual!=digitOf(expected))return -1;
            }
        }
        return offset==input.length()?errors:-1;
    }
    private static boolean explicitTone(String input){
        for(int i=0;i<input.length();i++)if(TONES.indexOf(input.charAt(i))>=0)return true;
        return false;
    }
    private static final int TOLERANT_LIMIT=6;
    private static final int EXACT_FIRST=3;
    private static void rememberStrict(Set<String> words,List<Entry> bucket,String input){
        if(bucket!=null)for(Entry e:bucket)if(matches(input,e.reading,false))words.add(e.word);
    }
    private static void corrected(Map<String,Choice> out,Set<String> strictWords,String input,String word,String reading,boolean hasFull){
        if(out.size()>=TOLERANT_LIMIT||strictWords.contains(word)||toneErrors(input,reading)!=1)return;
        if(hasFull&&word.codePointCount(0,word.length())<2)return;
        out.putIfAbsent(word,new Choice(word,reading,input.length(),true));
    }
    private static void correctedDirect(Map<String,Choice> out,Set<String> strictWords,String input,List<Entry> bucket,boolean hasFull,int limit){
        if(bucket==null)return;
        int initial=out.size();
        for(Entry e:bucket){
            corrected(out,strictWords,input,e.word,e.reading,hasFull);
            if(out.size()>=TOLERANT_LIMIT||out.size()-initial>=limit)break;
        }
    }
    // A separate bounded pass after ordinary ranking. Strict candidates retain
    // their relative order; corrections never participate in ordinary ranking.
    List<Choice> suggestTolerant(String input,List<Choice> strictRanked){
        if(input.isEmpty()||input.length()>MAX_INPUT||!explicitTone(input))return strictRanked;
        StringBuilder code=new StringBuilder();
        int[] offsets=new int[input.length()+1];
        for(int i=0;i<input.length();i++){
            char t=input.charAt(i);
            if(Reading.boundary(t))offsets[code.length()]=i+1;
            else{
                char digit=digitOf(t);
                if(digit==0)return strictRanked;
                code.append(digit);offsets[code.length()]=i+1;
            }
        }
        if(code.length()==0||offsets[0]!=0)return strictRanked;
        boolean hasFull=false;
        int fullCount=0,insert=0;
        Set<String> strictWords=new HashSet<>();
        for(int i=0;i<strictRanked.size();i++){
            Choice c=strictRanked.get(i);
            if(c.consumed==input.length()&&!c.corrected){
                strictWords.add(c.word);hasFull=true;
                if(++fullCount<=EXACT_FIRST)insert=i+1;
            }
        }
        String digits=code.toString();
        // Do not present a mistaken reading for a word with an exact dictionary
        // reading even if that exact reading was outside the visible candidate cap.
        List<Entry> personal=personalByCode.get(digits),auto=autoByCode.get(digits),standard=entriesByCode.get(digits);
        rememberStrict(strictWords,personal,input);rememberStrict(strictWords,auto,input);rememberStrict(strictWords,standard,input);
        hasFull|=!strictWords.isEmpty();
        int boundaries=0;
        for(int i=0;i<input.length();i++)if(Reading.boundary(input.charAt(i)))boundaries++;
        if(hasFull&&digits.length()<=3&&boundaries==1&&Reading.boundary(input.charAt(input.length()-1)))return strictRanked;
        LinkedHashMap<String,Choice> candidates=new LinkedHashMap<>();
        correctedDirect(candidates,strictWords,input,personal,hasFull,TOLERANT_LIMIT);
        correctedDirect(candidates,strictWords,input,auto,hasFull,TOLERANT_LIMIT);
        correctedDirect(candidates,strictWords,input,standard,hasFull,3);
        // With multiple syllables, decode one-error paths to cover phrases that
        // are not present as a whole in the dictionary. A separate beam per
        // error count prevents an exact prefix from eliminating corrected paths.
        if(candidates.size()<TOLERANT_LIMIT&&digits.length()>=2){
            Beam beam=decodeTolerant(digits,offsets,input);
            for(int i=0;i<beam.size&&candidates.size()<TOLERANT_LIMIT;i++){
                Path p=beam.paths[i];
                corrected(candidates,strictWords,input,p.word,p.reading,hasFull);
            }
        }
        correctedDirect(candidates,strictWords,input,standard,hasFull,TOLERANT_LIMIT);
        if(candidates.isEmpty())return strictRanked;
        // A missing exact full candidate permits manual recovery first. If
        // exact candidates exist, keep up to three full candidates before it.
        List<Choice> out=new ArrayList<>(MAX_CANDIDATES);
        out.addAll(strictRanked.subList(0,insert));
        for(Choice c:candidates.values())if(out.size()<MAX_CANDIDATES)out.add(c);
        for(int i=insert;i<strictRanked.size()&&out.size()<MAX_CANDIDATES;i++)out.add(strictRanked.get(i));
        return out;
    }

    private Beam decodeTolerant(String code,int[] offsets,String input){
        int n=code.length();
        Beam[][] beams=new Beam[n+1][2];
        for(int i=0;i<=n;i++){beams[i][0]=new Beam();beams[i][1]=new Beam();}
        beams[0][0].paths[0]=new Path("","",0);beams[0][0].size=1;
        for(int start=0;start<n;start++){
            if(beams[start][0].size+beams[start][1].size==0)continue;
            for(int end=start+1;end<=Math.min(n,start+24);end++){
                String digits=code.substring(start,end);
                List<Entry> standard=entriesByCode.get(digits),custom=personalByCode.get(digits),auto=autoByCode.get(digits);
                if(standard==null&&custom==null&&auto==null)continue;
                String part=input.substring(offsets[start],offsets[end]);
                tolerantExtend(beams[start],beams[end],part,custom,true);
                tolerantExtend(beams[start],beams[end],part,auto,false);
                tolerantExtend(beams[start],beams[end],part,standard,false);
            }
        }
        Beam last=beams[n][1];
        if(phrases!=null&&n>=4&&n<=18&&last.size>1){
            for(int i=0;i<last.size;i++){
                Path a=last.paths[i];
                if(a.word.length()<3||a.word.length()>6)continue;
                int support=phrases.suffix(a.word);
                if(support<190)continue;
                int score=a.score+Math.min(245,support),at=i;
                while(at>0&&last.paths[at-1].score<score){last.paths[at]=last.paths[at-1];at--;}
                last.paths[at]=new Path(a.word,a.reading,score);
            }
        }
        return last;
    }
    private void tolerantExtend(Beam[] from,Beam[] to,String part,List<Entry> entries,boolean custom){
        if(entries==null)return;
        int[][] count=new int[2][2];
        boolean marked=explicitTone(part);
        for(Entry e:entries){
            int errors=toneErrors(part,e.reading);
            if(errors<0||(errors==1&&from[0].size==0))continue;
            int length=e.word.codePointCount(0,e.word.length()),multi=length>1?1:0;
            if(count[errors][multi]>=8)continue;
            count[errors][multi]++;
            int frequency=e.score;
            if(phrases!=null&&length>=2&&frequency<700)frequency=Math.max(frequency,Math.min(700,phrases.suffix(e.word)*7));
            int score=(custom?-190:frequency-1550+165*Math.min(3,length-1))-(errors==1?360:0);
            for(int used=0;used+errors<=1;used++){
                if(from[used].size==0)continue;
                for(int i=0;i<from[used].size;i++){
                    Path prev=from[used].paths[i];
                    int total=prev.score+score;
                    if(phrases!=null&&!prev.word.isEmpty())total+=phrases.join(prev.word,e.word);
                    to[used+errors].extend(prev,e,total);
                }
            }
            if(count[0][0]>=8&&count[0][1]>=8&&(!marked||count[1][0]>=8&&count[1][1]>=8))break;
        }
    }

    // Avoid doing additional work on every key. Keep the bar ranking (including
    // partial matches) and append all other full matches only when requested.
    List<Choice> expanded(String input, List<Choice> bar) {
        LinkedHashMap<String,Choice> result = new LinkedHashMap<>();
        for (Choice c : bar) addChoice(result,c);
        StringBuilder code = new StringBuilder();
        for (int i=0; i<input.length(); i++) {
            char ch = input.charAt(i);
            if (!Reading.boundary(ch)) code.append(digitOf(ch));
        }
        String digits = code.toString();
        more(result,personalByCode.get(digits),input);
        more(result,autoByCode.get(digits),input);
        more(result,entriesByCode.get(digits),input);
        return new ArrayList<>(result.values());
    }

    // Only the expanded picker needs all matching first characters. Keep this
    // work out of the per-key ranking path and do not split a locked syllable.
    List<Choice> expandedForPick(String input, List<Choice> bar) {
        List<Choice> full = expanded(input,bar);
        LinkedHashMap<String,Choice> result = new LinkedHashMap<>();
        for (Choice c : full) addChoice(result,c);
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
                List<Entry> custom=personalByCode.get(digits),auto=autoByCode.get(digits);
                if(standard==null&&custom==null&&auto==null)continue;
                String part=input.substring(offsets[start],offsets[end]);
                if(custom!=null)extend(prefix,beams[end],part,custom,true);
                if(auto!=null)extend(prefix,beams[end],part,auto,false);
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
            int cap=prefix.paths[0].word.isEmpty()&&part.length()<=3?10:12;
            if((singles>=cap&&words>=cap)||(++checked>96&&singles+words>=cap))break;
            if(e.word.length()>1?words>=cap:singles>=cap)continue;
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

    private static void addChoice(Map<String,Choice> results,Choice c){
        results.putIfAbsent(c.word+"\t"+c.consumed,c);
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
