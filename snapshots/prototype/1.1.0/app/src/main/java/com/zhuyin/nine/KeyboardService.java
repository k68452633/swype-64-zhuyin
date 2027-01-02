package com.zhuyin.nine;

import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.inputmethodservice.InputMethodService;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class KeyboardService extends InputMethodService {
    private enum Mode { ZHUYIN, SYMBOLS, ENGLISH, NUMBERS }
    private static final String[] SYMBOL_ROWS = {
        "ㄅㄉˇˋㄓˊ˙ㄚㄞㄢㄦ", "ㄆㄊㄍㄐㄔㄗㄧㄛㄟㄣ", "ㄇㄋㄎㄑㄕㄘㄨㄜㄠㄤ", "ㄈㄌㄏㄒㄖㄙㄩㄝㄡㄥ"
    };
    private static final String[] TONE_NAMES = {"一聲", "二聲", "三聲", "四聲", "輕聲"};
    private Mode mode = Mode.ZHUYIN;
    private Mode typingMode = Mode.ZHUYIN;
    private final StringBuilder input = new StringBuilder();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService loader = Executors.newSingleThreadExecutor();
    private ZhuyinEngine engine;
    private DictionaryStore dictionaryStore;
    private List<PersonalDictionary.Entry> indexedPersonalEntries;
    private List<ZhuyinEngine.Choice> choices = Collections.emptyList();
    private boolean dictionaryError;
    private boolean closed;
    private boolean password;
    private boolean shifted;
    private boolean capsLock;
    private long lastShift;
    private int action;
    private int selectionStart = -1;
    private int selectionEnd = -1;
    private int expectedSelection = -1;
    private int exactKey = -1;
    private int rowHeight;
    private int surface;
    private int keyColor;
    private int specialColor;
    private int foreground;
    private int muted;
    private int accent;
    private int accentText;
    private LinearLayout root;
    private LinearLayout candidates;
    private HorizontalScrollView candidateScroll;
    private TextView reading;

    @Override
    public void onCreate() {
        super.onCreate();
        loader.execute(() -> {
            try {
                ZhuyinEngine loaded = new ZhuyinEngine(new InputStreamReader(
                        getAssets().open("lexicon.tsv"), StandardCharsets.UTF_8));
                DictionaryStore store = openPersonalDictionary();
                main.post(() -> {
                    if (closed) return;
                    dictionaryStore = store;
                    engine = loaded;
                    updateCandidates();
                });
            } catch (IOException | RuntimeException failure) {
                android.util.Log.e("ZhuyinKeyboard", "Cannot load lexicon", failure);
                main.post(() -> {
                    dictionaryError = true;
                    if (!closed) updateCandidates();
                });
            }
        });
    }

    private DictionaryStore openPersonalDictionary() {
        try {
            return DictionaryStore.get(this);
        } catch (IOException failure) {
            android.util.Log.w("ZhuyinKeyboard", "Cannot load personal dictionary", failure);
            return null;
        }
    }

    @Override
    public void onDestroy() {
        closed = true;
        loader.shutdownNow();
        super.onDestroy();
    }

    @Override
    public boolean onEvaluateFullscreenMode() {
        return false;
    }

    @Override
    public void onStartInput(EditorInfo info, boolean restarting) {
        super.onStartInput(info, restarting);
        clearInput();
        if (info == null) return;
        selectionStart = info.initialSelStart;
        selectionEnd = info.initialSelEnd;
        expectedSelection = -1;
        int type = info.inputType & InputType.TYPE_MASK_CLASS;
        int variation = info.inputType & InputType.TYPE_MASK_VARIATION;
        password = (type == InputType.TYPE_CLASS_TEXT && (
                variation == InputType.TYPE_TEXT_VARIATION_PASSWORD
                || variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                || variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD))
                || (type == InputType.TYPE_CLASS_NUMBER
                && variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        boolean numeric = type == InputType.TYPE_CLASS_NUMBER || type == InputType.TYPE_CLASS_PHONE
                || type == InputType.TYPE_CLASS_DATETIME;
        boolean ascii = (info.imeOptions & EditorInfo.IME_FLAG_FORCE_ASCII) != 0
                || (type == InputType.TYPE_CLASS_TEXT && (variation == InputType.TYPE_TEXT_VARIATION_URI
                || variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                || variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS));
        mode = numeric ? Mode.NUMBERS : (password || ascii ? Mode.ENGLISH : typingMode);
        action = (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
                ? EditorInfo.IME_ACTION_NONE : info.imeOptions & EditorInfo.IME_MASK_ACTION;
        shifted = false;
        capsLock = false;
        lastShift = 0;
        render();
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        clearInput();
        updateCandidates();
        super.onFinishInputView(finishingInput);
    }

    @Override
    public View onCreateInputView() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        render();
        return root;
    }

    @Override
    public void onUpdateSelection(int oldStart, int oldEnd, int newStart, int newEnd,
                                  int candidatesStart, int candidatesEnd) {
        super.onUpdateSelection(oldStart, oldEnd, newStart, newEnd, candidatesStart, candidatesEnd);
        boolean ownCommit = expectedSelection >= 0
                && expectedSelection == newStart && newStart == newEnd;
        expectedSelection = -1;
        selectionStart = newStart;
        selectionEnd = newEnd;
        if (!ownCommit && oldStart >= 0 && (oldStart != newStart || oldEnd != newEnd)
                && input.length() > 0) {
            clearInput();
            updateCandidates();
        }
    }

    private void render() {
        if (root == null) return;
        root.removeAllViews();
        boolean night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        boolean landscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        rowHeight = landscape ? 38 : 52;
        surface = Color.parseColor(night ? "#11221F" : "#E4ECE8");
        keyColor = Color.parseColor(night ? "#21332F" : "#FFFFFF");
        specialColor = Color.parseColor(night ? "#2B423A" : "#CBDBD4");
        foreground = Color.parseColor(night ? "#EDF6F1" : "#142820");
        muted = Color.parseColor(night ? "#A8C1B4" : "#476456");
        accent = Color.parseColor(night ? "#A2E2CB" : "#194E48");
        accentText = Color.parseColor(night ? "#102A24" : "#FFFFFF");
        root.setPadding(dp(5), dp(3), dp(5), dp(5));
        root.setBackgroundColor(surface);

        reading = null;
        candidates = null;
        if (mode == Mode.ZHUYIN) {
            reading = label("", 13, muted);
            reading.setGravity(Gravity.CENTER_VERTICAL);
            reading.setPadding(dp(8), 0, dp(8), 0);
            reading.setSingleLine();
            reading.setEllipsize(android.text.TextUtils.TruncateAt.START);
            candidateScroll = new HorizontalScrollView(this);
            candidateScroll.setHorizontalScrollBarEnabled(false);
            candidates = horizontal();
            candidateScroll.addView(candidates, new HorizontalScrollView.LayoutParams(-2, -1));
            root.addView(reading, new LinearLayout.LayoutParams(-1, dp(22)));
            root.addView(candidateScroll, new LinearLayout.LayoutParams(-1, dp(landscape ? 38 : 46)));
            renderZhuyin(landscape);
        } else if (mode == Mode.SYMBOLS) {
            renderSymbols();
        } else if (mode == Mode.ENGLISH) {
            renderEnglish();
        } else {
            renderNumbers();
        }
        renderBottom();
        updateCandidates();
    }

    private void renderZhuyin(boolean landscape) {
        LinearLayout tones = addRow(landscape ? 34 : 43);
        for (int i = 0; i < ZhuyinEngine.TONES.length(); i++) {
            char tone = ZhuyinEngine.TONES.charAt(i);
            TextView view = key(tones, String.valueOf(tone), 1, 19, specialColor, foreground,
                    () -> addTone(tone));
            view.setContentDescription(TONE_NAMES[i]);
        }
        for (int row = 0; row < 3; row++) {
            LinearLayout line = addRow(rowHeight);
            for (int col = 1; col <= 3; col++) addGroup(line, row * 3 + col, 1);
        }
        LinearLayout last = addRow(rowHeight);
        key(last, "，", 1, 22, specialColor, foreground, () -> insert("，"));
        addGroup(last, 0, 1);
        addBackspace(last, 1);
    }

    private void addGroup(LinearLayout line, int index, float weight) {
        String group = ZhuyinEngine.GROUPS[index];
        TextView view = key(line, group, weight, 19, keyColor, foreground,
                () -> append((char) ('0' + index)));
        view.setContentDescription(index + "，" + group);
        view.setOnLongClickListener(v -> {
            exactKey = index;
            updateCandidates();
            return true;
        });
    }

    private void renderSymbols() {
        for (String symbols : SYMBOL_ROWS) {
            LinearLayout row = addRow(rowHeight);
            for (int i = 0; i < symbols.length(); i++) {
                String symbol = symbols.substring(i, i + 1);
                int tone = ZhuyinEngine.TONES.indexOf(symbol.charAt(0));
                TextView view = key(row, symbol, 1, 19, tone < 0 ? keyColor : specialColor,
                        foreground, () -> commit(symbol));
                if (tone >= 0) view.setContentDescription(TONE_NAMES[tone]);
            }
        }
    }

    private void renderEnglish() {
        for (String letters : new String[]{"qwertyuiop", "asdfghjkl", "zxcvbnm"}) {
            LinearLayout line = addRow(rowHeight);
            if (letters.length() == 9) line.setPadding(dp(13), 0, dp(13), 0);
            if (letters.length() == 7) {
                key(line, capsLock ? "⇪" : "⇧", 1.35f, 23,
                        shifted ? accent : specialColor, shifted ? accentText : foreground,
                        this::shift).setContentDescription("Shift");
            }
            for (int i = 0; i < letters.length(); i++) {
                String c = letters.substring(i, i + 1);
                String value = shifted ? c.toUpperCase(Locale.ROOT) : c;
                key(line, value, 1, 20, keyColor, foreground, () -> {
                    commit(value);
                    if (shifted && !capsLock) {
                        shifted = false;
                        render();
                    }
                });
            }
            if (letters.length() == 7) addBackspace(line, 1.35f);
        }
    }

    private void renderNumbers() {
        for (String row : new String[]{"123", "456", "789", "-0."}) {
            LinearLayout line = addRow(rowHeight);
            for (int i = 0; i < row.length(); i++) {
                String value = row.substring(i, i + 1);
                key(line, value, 1, 22, keyColor, foreground, () -> commit(value));
            }
            if (row.equals("123")) addBackspace(line, 1);
            else {
                String symbol = row.equals("456") ? "+" : row.equals("789") ? "/" : ":";
                key(line, symbol, 1, 21, specialColor, foreground, () -> commit(symbol));
            }
        }
    }

    private void renderBottom() {
        LinearLayout line = addRow(rowHeight);
        if (!password) {
            modeKey(line, "注音", Mode.ZHUYIN);
            modeKey(line, "ㄅㄆ", Mode.SYMBOLS);
        }
        modeKey(line, "EN", Mode.ENGLISH);
        modeKey(line, "123", Mode.NUMBERS);
        String space = mode == Mode.ZHUYIN && input.length() > 0 ? "選字" : "空白";
        TextView spaceKey = key(line, space, 2.2f, 15, keyColor, foreground, this::space);
        spaceKey.setContentDescription("空白或選字");
        if (mode == Mode.ENGLISH) {
            key(line, ".", 0.67f, 20, keyColor, foreground, () -> commit("."));
            key(line, "@", 0.8f, 17, specialColor, foreground, () -> commit("@"));
        }
        if (mode == Mode.ZHUYIN) key(line, "。", 0.75f, 20, specialColor, foreground, () -> insert("。"));
        if (mode == Mode.SYMBOLS) {
            key(line, "ˉ", 0.7f, 19, specialColor, foreground, () -> commit("ˉ"))
                    .setContentDescription(TONE_NAMES[0]);
            addBackspace(line, 1);
        }
        key(line, enterLabel(), 1.2f, 15, accent, accentText, this::enter);
        spaceKey.setTag("space");
    }

    private void modeKey(LinearLayout line, String name, Mode target) {
        boolean active = mode == target;
        TextView view = key(line, name, 1, 14, active ? accent : specialColor,
                active ? accentText : foreground, () -> switchMode(target));
        view.setContentDescription(switch (target) {
            case ZHUYIN -> "九鍵注音選字";
            case SYMBOLS -> "直接輸入注音符號";
            case ENGLISH -> "英文";
            case NUMBERS -> "數字";
        });
        view.setSelected(active);
    }

    private void switchMode(Mode target) {
        if (target == mode) return;
        commitPending();
        mode = target;
        if (!password && target != Mode.NUMBERS) typingMode = target;
        shifted = false;
        capsLock = false;
        lastShift = 0;
        render();
    }

    private void shift() {
        long now = android.os.SystemClock.uptimeMillis();
        if (capsLock) {
            capsLock = false;
            shifted = false;
            lastShift = 0;
        } else if (shifted && now - lastShift < 450) {
            capsLock = true;
        } else {
            shifted = !shifted;
            lastShift = now;
        }
        render();
    }

    private void updateCandidates() {
        if (reading == null || candidates == null) return;
        refreshPersonalEntries();
        choices = engine != null ? engine.suggest(input.toString()) : Collections.emptyList();
        candidates.removeAllViews();
        candidateScroll.scrollTo(0, 0);
        View spacer = root.findViewWithTag("space");
        if (spacer instanceof TextView) ((TextView) spacer).setText(input.length() > 0 ? "選字" : "空白");

        if (exactKey >= 0) {
            reading.setText("選擇此鍵的注音或數字");
            String symbols = ZhuyinEngine.GROUPS[exactKey];
            for (int i = 0; i < symbols.length(); i++) {
                char symbol = symbols.charAt(i);
                candidateButton(String.valueOf(symbol), null, () -> append(symbol), false);
            }
            String number = Integer.toString(exactKey);
            candidateButton(number, null, () -> insert(number), false);
            candidateButton("取消", null, () -> {
                exactKey = -1;
                updateCandidates();
            }, false);
            return;
        }

        if (input.length() == 0) {
            reading.setText(engine != null ? "" : dictionaryError ? "詞庫無法載入" : "正在載入離線詞庫");
            return;
        }
        String tokens = input.toString();
        reading.setText(choices.isEmpty()
                ? tokens + (engine == null ? "" : "　沒有相符的字詞")
                : ZhuyinEngine.displayReading(choices.get(0).reading()) + "　·　" + tokens);
        int index = 0;
        for (ZhuyinEngine.Choice choice : choices) {
            candidateButton(choice.word(), ZhuyinEngine.displayReading(choice.reading()),
                    () -> select(choice), index++ == 0);
        }
    }

    private void refreshPersonalEntries() {
        if (engine == null || dictionaryStore == null) return;
        List<PersonalDictionary.Entry> entries = dictionaryStore.entries();
        if (entries != indexedPersonalEntries) {
            engine.setPersonalEntries(entries);
            indexedPersonalEntries = entries;
        }
    }

    private void candidateButton(String value, String pronunciation, Runnable action, boolean primary) {
        TextView view = label(value, 21, primary ? accentText : foreground);
        view.setMinWidth(dp(49));
        view.setPadding(dp(11), 0, dp(11), 0);
        if (pronunciation != null) view.setContentDescription(value + "，" + pronunciation);
        view.setBackground(keyBackground(primary ? accent : keyColor));
        view.setOnClickListener(v -> action.run());
        view.setFocusable(true);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, -1);
        size.setMargins(dp(2), dp(2), dp(2), dp(2));
        candidates.addView(view, size);
    }

    private void append(char token) {
        exactKey = -1;
        if (input.length() < ZhuyinEngine.MAX_INPUT) input.append(token);
        updateCandidates();
    }

    private void addTone(char tone) {
        if (input.length() == 0) return;
        int last = input.length() - 1;
        if (ZhuyinEngine.TONES.indexOf(input.charAt(last)) >= 0) {
            input.setCharAt(last, tone);
            updateCandidates();
        } else {
            append(tone);
        }
    }

    private void select(ZhuyinEngine.Choice choice) {
        input.delete(0, choice.consumed());
        exactKey = -1;
        commit(choice.word());
        updateCandidates();
    }

    private void space() {
        if (input.length() == 0) commit(" ");
        else if (!choices.isEmpty()) select(choices.get(0));
    }

    private void clearInput() {
        input.setLength(0);
        choices = Collections.emptyList();
        exactKey = -1;
    }

    private boolean commitPending() {
        if (input.length() == 0) return false;
        if (!choices.isEmpty() && choices.get(0).consumed() == input.length()) {
            String word = choices.get(0).word();
            clearInput();
            commit(word);
            updateCandidates();
        } else {
            clearInput();
            updateCandidates();
        }
        return true;
    }

    private void insert(String text) {
        commitPending();
        commit(text);
    }

    private void commit(String text) {
        InputConnection connection = getCurrentInputConnection();
        if (connection != null) {
            if (selectionStart >= 0 && selectionEnd >= 0) {
                expectedSelection = Math.min(selectionStart, selectionEnd) + text.length();
            }
            if (!connection.commitText(text, 1)) expectedSelection = -1;
        }
    }

    private void enter() {
        if (commitPending()) return;
        if (!sendDefaultEditorAction(true)) sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
    }

    private String enterLabel() {
        return switch (action) {
            case EditorInfo.IME_ACTION_SEARCH -> "搜尋";
            case EditorInfo.IME_ACTION_SEND -> "送出";
            case EditorInfo.IME_ACTION_DONE -> "完成";
            case EditorInfo.IME_ACTION_GO -> "前往";
            case EditorInfo.IME_ACTION_NEXT -> "下一個";
            default -> "換行";
        };
    }

    private void backspace() {
        if (exactKey >= 0) {
            exactKey = -1;
            updateCandidates();
        } else if (input.length() > 0) {
            input.deleteCharAt(input.length() - 1);
            updateCandidates();
        } else {
            InputConnection connection = getCurrentInputConnection();
            if (connection == null) return;
            CharSequence selected = password ? null : connection.getSelectedText(0);
            if (selected != null && selected.length() > 0) connection.commitText("", 1);
            else if (!connection.deleteSurroundingTextInCodePoints(1, 0)) sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
        }
    }

    private void addBackspace(LinearLayout line, float weight) {
        TextView delete = key(line, "⌫", weight, 23, specialColor, foreground, this::backspace);
        delete.setContentDescription("倒退刪除");
        class RepeatDelete implements View.OnTouchListener, View.OnAttachStateChangeListener {
            private boolean repeated;
            private final Runnable repeat = new Runnable() {
                @Override public void run() {
                    repeated = true;
                    backspace();
                    delete.postDelayed(this, 70);
                }
            };

            @Override public boolean onTouch(View view, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        repeated = false;
                        view.postDelayed(repeat, 430);
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        view.removeCallbacks(repeat);
                        if (repeated) {
                            view.setPressed(false);
                            return true;
                        }
                        break;
                    default:
                        break;
                }
                return false;
            }
            @Override public void onViewAttachedToWindow(View view) {}
            @Override public void onViewDetachedFromWindow(View view) {
                view.removeCallbacks(repeat);
            }
        }
        RepeatDelete repeatDelete = new RepeatDelete();
        delete.setOnTouchListener(repeatDelete);
        delete.addOnAttachStateChangeListener(repeatDelete);
    }

    private TextView key(LinearLayout row, String text, float weight, int size, int background,
                         int color, Runnable action) {
        TextView view = label(text, size, color);
        view.setBackground(keyBackground(background));
        view.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            action.run();
        });
        view.setFocusable(true);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, weight);
        params.setMargins(dp(2), dp(2), dp(2), dp(2));
        row.addView(view, params);
        return view;
    }

    private RippleDrawable keyBackground(int color) {
        GradientDrawable chip = new GradientDrawable();
        chip.setColor(color);
        chip.setCornerRadius(dp(9));
        return new RippleDrawable(ColorStateList.valueOf(0x24058C70), chip, null);
    }

    private TextView label(String text, int size, int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(color);
        view.setTextSize(size);
        view.setGravity(Gravity.CENTER);
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return view;
    }

    private LinearLayout addRow(int height) {
        LinearLayout line = horizontal();
        root.addView(line, new LinearLayout.LayoutParams(-1, dp(height)));
        return line;
    }

    private LinearLayout horizontal() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }

    private int dp(float size) {
        return Math.round(size * getResources().getDisplayMetrics().density);
    }
}
