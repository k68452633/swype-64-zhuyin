package tw.nine;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.io.Writer;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Pattern;

final class PersonalDictionary {
    static final class Entry {
        final String word; String word(){return word;}
        final String reading; String reading(){return reading;}
        Entry(String word, String reading){this.word=word;this.reading=reading;}
        @Override public boolean equals(Object other){return other instanceof Entry && word.equals(((Entry)other).word)&&reading.equals(((Entry)other).reading);}
        @Override public int hashCode(){return 31*word.hashCode()+reading.hashCode();}
    }
    static final class ImportResult {
        final int added; int added(){return added;}
        final int duplicates; int duplicates(){return duplicates;}
        ImportResult(int added, int duplicates){this.added=added;this.duplicates=duplicates;}
    }
    private static final String HEADER = "詞彙\t注音";
    private static final int MAX_ENTRIES = 5000;
    private static final int MAX_BYTES = 4 * 1024 * 1024;
    private static final Pattern SPACES = Pattern.compile("[\\s\\u3000]+");

    private PersonalDictionary() {}

    static Entry entry(String word, String pronunciation) {
        if (word.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("詞彙請使用單行文字。");
        }
        word = word.trim();
        if(pronunciation.trim().isEmpty()){
            if(!LatinTerms.term(word))throw new IllegalArgumentException("請填寫注音，或輸入 2 到 254 個不含空白的英數符號。");
            return new Entry(word,"");
        }
        if (word.isEmpty() || word.codePointCount(0, word.length()) > 80) {
            throw new IllegalArgumentException("詞彙須為 1 至 80 字。");
        }
        String separated = SPACES.matcher(pronunciation).replaceAll(" ").trim();
        StringBuilder reading = new StringBuilder();
        int tokenCount = 0;
        for (String syllable : separated.split(" ")) {
            int tone = 0;
            StringBuilder symbols = new StringBuilder();
            for (int i = 0; i < syllable.length(); i++) {
                char symbol = syllable.charAt(i);
                int mark = ZhuyinEngine.TONES.indexOf(symbol);
                if (symbol >= 'ㄅ' && symbol <= 'ㄩ') {
                    symbols.append(symbol);
                } else if (mark >= 0 && tone == 0 && (i == syllable.length() - 1 || (mark == 4 && i == 0))) {
                    tone = mark + 1;
                } else {
                    throw new IllegalArgumentException("請輸入注音與聲調，音節之間用空白分隔。");
                }
            }
            if (symbols.length() < 1 || symbols.length() > 3) {
                throw new IllegalArgumentException("每個音節需有 1 至 3 個注音符號。");
            }
            if (reading.length() > 0) reading.append(' ');
            reading.append(symbols).append(tone == 0 ? 1 : tone);
            tokenCount += symbols.length() + 1;
            if (tokenCount > ZhuyinEngine.MAX_INPUT) {
                throw new IllegalArgumentException("讀音太長，請縮短注音讀音或使用簡寫。");
            }
        }
        return new Entry(word, reading.toString());
    }

    static List<Entry> read(InputStream input) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int count;
        while ((count = input.read(buffer)) != -1) {
            if (bytes.size() + count > MAX_BYTES) throw new IOException("詞典檔案超過 4 MB。");
            bytes.write(buffer, 0, count);
        }
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes.toByteArray())).toString();
        } catch (java.nio.charset.CharacterCodingException badEncoding) {
            throw new IOException("詞典檔案須使用 UTF-8 編碼。", badEncoding);
        }
        if (text.startsWith("\uFEFF")) text = text.substring(1);
        List<Entry> entries = new ArrayList<>();
        try (BufferedReader lines = new BufferedReader(new StringReader(text))) {
            String line;
            int number = 0;
            boolean firstRow = true;
            while ((line = lines.readLine()) != null) {
                number++;
                if (line.trim().isEmpty()) continue;
                if (firstRow && HEADER.equals(line)) {
                    firstRow = false;
                    continue;
                }
                firstRow = false;
                String[] columns = line.split("\t", -1);
                if (columns.length != 2) throw new IOException("第 " + number + " 行須以 Tab 分隔兩欄。");
                try {
                    entries.add(entry(columns[0], columns[1]));
                    checkSize(entries.size());
                } catch (IllegalArgumentException invalid) {
                    throw new IOException("第 " + number + " 行：" + invalid.getMessage(), invalid);
                }
            }
        }
        return entries;
    }

    static void write(Writer output, List<Entry> entries) throws IOException {
        output.write(HEADER);
        output.write('\n');
        for (Entry entry : entries) {
            output.write(entry.word);
            output.write('\t');
            output.write(ZhuyinEngine.displayReading(entry.reading));
            output.write('\n');
        }
    }

    static List<Entry> merge(List<Entry> previous, List<Entry> incoming) {
        LinkedHashSet<Entry> result = new LinkedHashSet<>(previous);
        result.addAll(incoming);
        checkSize(result.size());
        return Collections.unmodifiableList(new ArrayList<>(result));
    }

    static void checkSize(int count) {
        if (count > MAX_ENTRIES) throw new IllegalArgumentException("詞典最多可存 5,000 筆。");
    }
}
