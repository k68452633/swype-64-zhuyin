package tw.nine;

import android.content.Context;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class DictionaryStore {
    private static volatile DictionaryStore instance;
    private volatile List<PersonalDictionary.Entry> literals=Collections.emptyList();
    static List<PersonalDictionary.Entry> literals(){
        DictionaryStore store=instance;
        return store==null?Collections.emptyList():store.literals;
    }
    private final AtomicFile file;
    private volatile List<PersonalDictionary.Entry> entries;

    static synchronized DictionaryStore get(Context context) throws IOException {
        if (instance == null) instance = new DictionaryStore(context);
        return instance;
    }

    private DictionaryStore(Context context) throws IOException {
        file = new AtomicFile(new File(context.getFilesDir(), "personal-dictionary.tsv"));
        try (InputStream original = file.openRead()) {
            entries = PersonalDictionary.merge(Collections.emptyList(), PersonalDictionary.read(original));
        } catch (FileNotFoundException missing) {
            if (file.getBaseFile().exists()) throw missing;
            entries = Collections.emptyList();
        }
        literals=LatinTerms.index(entries);
    }

    List<PersonalDictionary.Entry> entries() {
        return entries;
    }

    synchronized boolean save(PersonalDictionary.Entry previous, PersonalDictionary.Entry change) throws IOException {
        int position = previous == null ? entries.size() : entries.indexOf(previous);
        if (position < 0) return false;
        if (change.equals(previous)) return true;
        if (entries.contains(change) && previous == null) return false;
        List<PersonalDictionary.Entry> next = new ArrayList<>(entries);
        if (previous == null) {
            next.add(change);
        } else if (entries.contains(change)) {
            next.remove(position);
        } else {
            next.set(position, change);
        }
        PersonalDictionary.checkSize(next.size());
        persist(Collections.unmodifiableList(next));
        return true;
    }

    synchronized boolean addFirst(PersonalDictionary.Entry change) throws IOException {
        if (entries.contains(change)) return false;
        PersonalDictionary.checkSize(entries.size()+1);
        List<PersonalDictionary.Entry> next=new ArrayList<>(entries);
        next.add(0,change);
        persist(Collections.unmodifiableList(next));
        return true;
    }

    synchronized boolean delete(PersonalDictionary.Entry entry) throws IOException {
        List<PersonalDictionary.Entry> next = new ArrayList<>(entries);
        if (!next.remove(entry)) return false;
        persist(Collections.unmodifiableList(next));
        return true;
    }

    synchronized PersonalDictionary.ImportResult importEntries(List<PersonalDictionary.Entry> incoming) throws IOException {
        List<PersonalDictionary.Entry> merged = PersonalDictionary.merge(entries, incoming);
        int added = merged.size() - entries.size();
        if (added > 0) persist(merged);
        return new PersonalDictionary.ImportResult(added, incoming.size() - added);
    }

    synchronized void replaceEntries(List<PersonalDictionary.Entry> replacement) throws IOException {
        List<PersonalDictionary.Entry> next=PersonalDictionary.merge(Collections.emptyList(),replacement);
        if(!entries.equals(next))persist(next);
    }

    private void persist(List<PersonalDictionary.Entry> updated) throws IOException {
        FileOutputStream stream = file.startWrite();
        try {
            OutputStreamWriter writer = new OutputStreamWriter(stream, StandardCharsets.UTF_8);
            PersonalDictionary.write(writer, updated);
            writer.flush();
            stream.getFD().sync();
            file.finishWrite(stream);
            literals=LatinTerms.index(updated);
            entries = updated;
        } catch (IOException | RuntimeException failed) {
            file.failWrite(stream);
            throw failed;
        }
    }
}
