package tw.nine;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class DictionaryActivity extends Activity {
    private static final int IMPORT = 101;
    private static final int EXPORT = 102;
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private final List<Button> actions = new ArrayList<>();
    private ArrayAdapter<PersonalDictionary.Entry> adapter;
    private ListView list;
    private TextView summary;
    private EditText search;
    private List<PersonalDictionary.Entry> allEntries = java.util.Collections.emptyList();

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(15), dp(20), dp(15));
        LinearLayout insetRoot = new LinearLayout(this);
        insetRoot.addView(page, new LinearLayout.LayoutParams(-1, -1));
        setContentView(insetRoot);

        Button back = new Button(this);
        back.setText("返回");
        back.setOnClickListener(view -> finish());
        LinearLayout top = new LinearLayout(this);
        page.addView(top, new LinearLayout.LayoutParams(-1, -2));
        top.addView(back, new LinearLayout.LayoutParams(-2, -2));
        TextView title = new TextView(this);
        title.setText("個人詞典");
        title.setTextSize(28);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        page.addView(title);
        LinearLayout toolbar = new LinearLayout(this);
        page.addView(toolbar);
        addButton(toolbar, "新增詞彙", () -> edit(null));
        addButton(toolbar, "匯入", () -> chooseFile(IMPORT));
        addButton(toolbar, "匯出", () -> chooseFile(EXPORT));

        search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("搜尋詞彙、注音或英文");
        search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setContentDescription("搜尋個人詞典");
        page.addView(search,-1,-2);
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){filter();}
            public void afterTextChanged(android.text.Editable e){}
        });
        page.setFocusableInTouchMode(true);page.requestFocus();
        summary = new TextView(this);
        summary.setTextSize(14);
        summary.setPadding(0, dp(8), 0, dp(7));
        page.addView(summary);
        list = new ListView(this);
        adapter = new ArrayAdapter<PersonalDictionary.Entry>(this, android.R.layout.simple_list_item_2) {
            @Override
            public View getView(int position, View recycled, ViewGroup parent) {
                View row = recycled != null ? recycled : getLayoutInflater()
                        .inflate(android.R.layout.simple_list_item_2, parent, false);
                PersonalDictionary.Entry entry = getItem(position);
                TextView word = row.findViewById(android.R.id.text1);
                TextView pronunciation = row.findViewById(android.R.id.text2);
                word.setText(entry.word());
                pronunciation.setText(LatinTerms.literal(entry)?"英數符號・前綴提示":ZhuyinEngine.displayReading(entry.reading()));
                return row;
            }
        };
        adapter.setNotifyOnChange(false);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> edit(adapter.getItem(position)));
        page.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        work(store -> null);
    }

    private void edit(PersonalDictionary.Entry previous) {
        LinearLayout fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        fields.setPadding(dp(22), dp(5), dp(22), dp(5));
        EditText word = new EditText(this);
        word.setSingleLine(true);
        word.setHint("中文詞彙、英文、代號或電子郵件");
        fields.addView(word);
        EditText pronunciation = new EditText(this);
        pronunciation.setSingleLine(true);
        pronunciation.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        pronunciation.setHint("注音（英數符號請留空）");
        fields.addView(pronunciation);
        TextView hint = new TextView(this);
        hint.setText("英數符號留空讀音即可儲存，請勿儲存密碼。中文可長按注音鍵輸入讀音，音節用空白分隔。");
        fields.addView(hint);
        if (previous != null) {
            word.setText(previous.word());
            pronunciation.setText(ZhuyinEngine.displayReading(previous.reading()));
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(previous == null ? "新增詞彙" : "編輯詞彙")
                .setView(fields).setNegativeButton("取消", null)
                .setPositiveButton("儲存", null);
        if (previous != null) builder.setNeutralButton("刪除", (dialog, which) -> confirmDelete(previous));
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(unused -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            PersonalDictionary.Entry entry;
            try {
                entry = PersonalDictionary.entry(word.getText().toString(), pronunciation.getText().toString());
                if(ExcludedHan.contains(entry.word()))throw new IllegalArgumentException("詞彙含已停用的罕用字。");
            } catch (IllegalArgumentException invalid) {
                Toast.makeText(this, invalid.getMessage(), Toast.LENGTH_LONG).show();
                return;
            }
            dialog.dismiss();
            work(store -> store.save(previous, entry) ? "已儲存" : "詞彙已存在或已變更。");
        }));
        dialog.show();
    }

    private void confirmDelete(PersonalDictionary.Entry entry) {
        new AlertDialog.Builder(this).setTitle("刪除詞彙")
                .setMessage(entry.word() + "　" + ZhuyinEngine.displayReading(entry.reading()))
                .setNegativeButton("取消", null)
                .setPositiveButton("刪除", (dialog, button) -> work(store -> store.delete(entry)
                        ? "已刪除" : "此詞彙已刪除。"))
                .show();
    }

    private void chooseFile(int request) {
        Intent intent = new Intent(request == IMPORT ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(request == IMPORT ? "*/*" : "text/tab-separated-values");
        if (request == EXPORT) intent.putExtra(Intent.EXTRA_TITLE, "ZhuyinNine-dictionary.tsv");
        try {
            startActivityForResult(intent, request);
        } catch (ActivityNotFoundException missingPicker) {
            Toast.makeText(this, "無法開啟系統檔案選擇器。", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if ((requestCode != IMPORT && requestCode != EXPORT) || resultCode != RESULT_OK
                || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == IMPORT) {
            work(store -> {
                try (InputStream input = getContentResolver().openInputStream(uri)) {
                    if (input == null) throw new IOException("無法開啟詞典檔案。");
                    PersonalDictionary.ImportResult result = store.importEntries(PersonalDictionary.read(input));
                    return "已匯入 " + result.added() + " 筆，略過 " + result.duplicates() + " 筆重複詞。";
                }
            });
        } else if (requestCode == EXPORT) {
            work(store -> {
                try (OutputStream output = getContentResolver().openOutputStream(uri, "wt")) {
                    if (output == null) throw new IOException("無法寫入詞典檔案。");
                    try (OutputStreamWriter writer = new OutputStreamWriter(output, StandardCharsets.UTF_8)) {
                        PersonalDictionary.write(writer, store.entries());
                    }
                }
                return "已匯出詞典。";
            });
        }
    }

    private interface Job {
        String run(DictionaryStore store) throws IOException;
    }

    private void work(Job job) {
        setWorking(true);
        IO.execute(() -> {
            DictionaryStore store = null;
            String message;
            try {
                store = DictionaryStore.get(this);
                message = job.run(store);
            } catch (IOException | IllegalArgumentException | SecurityException failure) {
                String detail = failure.getLocalizedMessage();
                message = detail == null || detail.isEmpty() ? "詞典操作失敗。" : detail;
            }
            List<PersonalDictionary.Entry> entries = store == null ? null : store.entries();
            String feedback = message;
            runOnUiThread(() -> {
                if (isDestroyed() || isFinishing()) return;
                if (entries != null) {
                    allEntries=new ArrayList<>();
                    for(PersonalDictionary.Entry item:entries)if(!ExcludedHan.contains(item.word()))allEntries.add(item);
                    filter();
                }
                setWorking(false);
                if(entries==null)summary.setText("詞典無法載入");else filter();
                if (feedback != null) Toast.makeText(this, feedback, Toast.LENGTH_LONG).show();
            });
        });
    }

    static String searchKey(String value){
        return value.toLowerCase(java.util.Locale.ROOT).replaceAll("[\\s　]+","");
    }
    static boolean matches(PersonalDictionary.Entry item,String query){
        String q=searchKey(query);if(q.isEmpty())return true;
        String reading=searchKey(ZhuyinEngine.displayReading(item.reading()));
        String bare=reading.replaceAll("[ˉˊˇˋ˙]","");
        return searchKey(item.word()).contains(q)||reading.contains(q)||bare.contains(q)
                ||searchKey(item.reading()).contains(q);
    }
    private void filter(){
        if(adapter==null||summary==null||search==null)return;
        adapter.setNotifyOnChange(false);adapter.clear();
        for(PersonalDictionary.Entry item:allEntries)if(matches(item,search.getText().toString()))adapter.add(item);
        adapter.notifyDataSetChanged();
        summary.setText(adapter.getCount()+" / "+allEntries.size()+" 筆詞彙");
    }
    private void setWorking(boolean working) {
        for (Button button : actions) button.setEnabled(!working);
        list.setEnabled(!working);search.setEnabled(!working);
        if (working) summary.setText("處理中…");
    }

    private void addButton(LinearLayout row, String label, Runnable action) {
        Button button = new Button(this);
        button.setText(label);
        button.setOnClickListener(view -> action.run());
        actions.add(button);
        row.addView(button, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
