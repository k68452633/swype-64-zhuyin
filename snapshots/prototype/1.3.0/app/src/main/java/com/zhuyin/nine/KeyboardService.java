package com.zhuyin.nine;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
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
import android.view.inputmethod.InputMethodManager;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class KeyboardService extends InputMethodService {
    private enum Mode { ZHUYIN, ENGLISH, NUMBERS }
    private record Candidate(String text, String description, Runnable choose, boolean primary) {}
    private static final float ZHUYIN_SIDE_WEIGHT = .65f;
    private static final String[] PUNCTUATION = {"，", "。", "？", "！"};
    private static final String HEIGHT_PREF = "height_percent";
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
    private int toneHeight;
    private int heightPercent;
    private boolean adjustingHeight;
    private boolean expanded;
    private boolean voiceAllowed;
    private VoiceInput voice;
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
    private LinearLayout candidateGrid;
    private TextView expandButton;
    private TextView voiceButton;
    private TextView reading;

    @Override
    public void onCreate() {
        super.onCreate();
        heightPercent = KeyboardHeight.clamp(getSharedPreferences("keyboard", MODE_PRIVATE)
                .getInt(HEIGHT_PREF, KeyboardHeight.DEFAULT));
        voice = new VoiceInput(this, this::showMessage, this::commitVoiceText, this::updateVoiceButton);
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
        voice.cancel();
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
        voice.cancel();
        adjustingHeight = false;
        expanded = false;
        voiceAllowed = false;
        clearInput();
        if (info == null) {
            render();
            return;
        }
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
        voiceAllowed = !password && type == InputType.TYPE_CLASS_TEXT;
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
        voice.cancel();
        adjustingHeight = false;
        clearInput();
        updateCandidates();
        super.onFinishInputView(finishingInput);
    }

    @Override
    public View onCreateInputView() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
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
        Configuration configuration = getResources().getConfiguration();
        boolean night = (configuration.uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        boolean landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE;
        int toolbarHeight = landscape ? 34 : 42;
        int candidateHeight = landscape ? 36 : 44;
        int heightControl = landscape ? 38 : 44;
        toneHeight = landscape ? 33 : 43;
        int overhead = toolbarHeight + (adjustingHeight ? heightControl : 0);
        if (mode == Mode.ZHUYIN) overhead += candidateHeight + toneHeight;
        rowHeight = KeyboardHeight.row(heightPercent, landscape, configuration.screenHeightDp,
                overhead, mode == Mode.NUMBERS ? 5 : 4);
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
        candidateScroll = null;
        candidateGrid = null;
        expandButton = null;
        voiceButton = null;
        renderToolbar(toolbarHeight);
        if (adjustingHeight) renderHeightControl(heightControl);
        if (mode == Mode.ZHUYIN) {
            renderCandidateBar(candidateHeight);
            if (expanded) renderCandidateGrid();
            else renderZhuyin();
        } else if (mode == Mode.ENGLISH) {
            renderEnglish();
        } else {
            renderNumbers();
        }
        renderBottom();
        updateCandidates();
    }

    private void renderToolbar(int height) {
        LinearLayout tools = addRow(height);
        boolean showReading = mode == Mode.ZHUYIN && !expanded;
        TextView heightButton = key(tools, "高度", showReading ? 0 : 1, 14,
                adjustingHeight ? accent : specialColor, adjustingHeight ? accentText : foreground, () -> {
                    adjustingHeight = !adjustingHeight;
                    render();
                });
        heightButton.setContentDescription("調整鍵盤高度");
        if (showReading) {
            heightButton.getLayoutParams().width = dp(68);
            reading = readingLabel();
            tools.addView(reading, new LinearLayout.LayoutParams(0, -1, 1));
            return;
        }

        if (mode == Mode.ZHUYIN) addBackspace(tools, .8f);
        if (voiceAllowed) addVoiceKey(tools);
        addInputMethodKey(tools, "切換輸入法", 1.5f);
    }

    private void addVoiceKey(LinearLayout row) {
        voiceButton = key(row, "語音", 1, 14, specialColor, foreground, this::toggleVoice);
        updateVoiceButton();
    }

    private void addInputMethodKey(LinearLayout row, String text, float weight) {
        key(row, text, weight, 14, specialColor, foreground, () -> {
            voice.cancel();
            commitPending();
            getSystemService(InputMethodManager.class).showInputMethodPicker();
        }).setContentDescription("切換輸入法");
    }

    private void renderHeightControl(int height) {
        LinearLayout control = addRow(height);
        TextView scale = label(heightPercent + "%", 14, foreground);
        control.addView(scale, new LinearLayout.LayoutParams(dp(54), -1));
        SeekBar slider = new SeekBar(this);
        slider.setMax((KeyboardHeight.MAX - KeyboardHeight.MIN) / KeyboardHeight.STEP);
        slider.setProgress((heightPercent - KeyboardHeight.MIN) / KeyboardHeight.STEP);
        slider.setContentDescription("鍵盤高度百分比");
        control.addView(slider, new LinearLayout.LayoutParams(0, -1, 1));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            private boolean dragging;

            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int percent = KeyboardHeight.MIN + progress * KeyboardHeight.STEP;
                scale.setText(percent + "%");
                bar.setContentDescription("鍵盤高度 " + percent + "%");
                if (fromUser && !dragging) saveHeight(percent);
            }

            @Override public void onStartTrackingTouch(SeekBar bar) {
                dragging = true;
            }

            @Override public void onStopTrackingTouch(SeekBar bar) {
                dragging = false;
                saveHeight(KeyboardHeight.MIN + bar.getProgress() * KeyboardHeight.STEP);
            }
        });
        key(control, "完成", .35f, 14, accent, accentText, () -> {
            adjustingHeight = false;
            render();
        });
    }

    private void saveHeight(int percent) {
        if (heightPercent == percent) return;
        heightPercent = percent;
        getSharedPreferences("keyboard", MODE_PRIVATE).edit().putInt(HEIGHT_PREF, percent).apply();
        render();
    }

    private void toggleVoice() {
        if (voice.active()) {
            if (voice.finishing()) voice.cancel();
            else voice.finish();
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Intent permission = new Intent(this, VoicePermissionActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(permission);
            return;
        }
        voice.start(mode == Mode.ENGLISH ? "en-US" : "zh-TW");
    }

    private void updateVoiceButton() {
        if (voiceButton == null) return;
        voiceButton.setText(voice.finishing() ? "辨識" : voice.active() ? "聆聽" : "語音");
        voiceButton.setContentDescription(voice.finishing() ? "取消語音辨識"
                : voice.active() ? "完成語音輸入" : "開啟語音輸入");
    }

    private void commitVoiceText(String text) {
        if (!isInputViewShown() || !voiceAllowed) return;
        commitPending();
        commit(text);
    }

    private void showMessage(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private TextView readingLabel() {
        TextView label = label("", 13, muted);
        label.setGravity(Gravity.CENTER_VERTICAL);
        label.setPadding(dp(8), 0, dp(8), 0);
        label.setSingleLine();
        label.setEllipsize(android.text.TextUtils.TruncateAt.START);
        return label;
    }

    private void renderCandidateBar(int height) {
        LinearLayout bar = addRow(height);
        if (expanded) {
            reading = readingLabel();
            bar.addView(reading, new LinearLayout.LayoutParams(0, -1, 1));
        } else {
            candidateScroll = new HorizontalScrollView(this);
            candidateScroll.setHorizontalScrollBarEnabled(false);
            candidates = horizontal();
            candidateScroll.addView(candidates, new HorizontalScrollView.LayoutParams(-2, -1));
            bar.addView(candidateScroll, new LinearLayout.LayoutParams(0, -1, 1));
        }
        expandButton = key(bar, expanded ? "收合" : "展開", 0, 14, specialColor, foreground, () -> {
            expanded = !expanded;
            render();
        });
        expandButton.getLayoutParams().width = dp(60);
        expandButton.setContentDescription(expanded ? "收合候選區" : "展開候選區");
    }

    private void renderCandidateGrid() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        candidateGrid = new LinearLayout(this);
        candidateGrid.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(candidateGrid);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, dp(toneHeight + 3 * rowHeight)));
    }

    private void renderZhuyin() {
        LinearLayout tones = addRow(toneHeight);
        for (int i = 0; i < ZhuyinEngine.TONES.length(); i++) {
            char tone = ZhuyinEngine.TONES.charAt(i);
            TextView view = key(tones, String.valueOf(tone), 1, 19, specialColor, foreground,
                    () -> addTone(tone));
            view.setContentDescription(TONE_NAMES[i]);
            view.setOnLongClickListener(v -> {
                insert(String.valueOf(tone));
                return true;
            });
        }
        LinearLayout pad = addRow(3 * rowHeight);
        LinearLayout punctuation = addColumn(pad, ZHUYIN_SIDE_WEIGHT);
        for (String mark : PUNCTUATION) {
            key(columnRow(punctuation), mark, 1, 23, keyColor, foreground, () -> insert(mark));
        }

        LinearLayout groups = addColumn(pad, 3);
        for (int row = 0; row < 3; row++) {
            LinearLayout line = columnRow(groups);
            for (int col = 1; col <= 3; col++) addGroup(line, row * 3 + col, 1);
        }

        LinearLayout actions = addColumn(pad, ZHUYIN_SIDE_WEIGHT);
        addBackspace(columnRow(actions), 1);
        LinearLayout voiceRow = columnRow(actions);
        if (voiceAllowed) addVoiceKey(voiceRow);
        addInputMethodKey(columnRow(actions), "切換", 1);
    }

    private LinearLayout addColumn(LinearLayout row, float weight) {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        row.addView(column, new LinearLayout.LayoutParams(0, -1, weight));
        return column;
    }

    private LinearLayout columnRow(LinearLayout column) {
        LinearLayout row = horizontal();
        column.addView(row, new LinearLayout.LayoutParams(-1, 0, 1));
        return row;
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
        if (mode == Mode.ZHUYIN) {
            renderZhuyinBottom(line);
            return;
        }
        if (!password) modeKey(line, "注音", Mode.ZHUYIN);
        modeKey(line, "EN", Mode.ENGLISH);
        modeKey(line, "123", Mode.NUMBERS);
        addSpaceKey(line, 2.2f);
        if (mode == Mode.ENGLISH) {
            key(line, ".", 0.67f, 20, keyColor, foreground, () -> commit("."));
            key(line, "@", 0.8f, 17, specialColor, foreground, () -> commit("@"));
        }
        key(line, enterLabel(), 1.2f, 15, accent, accentText, this::enter);
    }

    private void renderZhuyinBottom(LinearLayout line) {
        LinearLayout left = columnRow(addColumn(line, ZHUYIN_SIDE_WEIGHT));
        modeKey(left, "?123", Mode.NUMBERS);
        LinearLayout middle = columnRow(addColumn(line, 3));
        modeKey(middle, "中/EN", Mode.ENGLISH);
        addGroup(middle, 0, 1);
        addSpaceKey(middle, 1);
        LinearLayout right = columnRow(addColumn(line, ZHUYIN_SIDE_WEIGHT));
        key(right, enterLabel(), 1, 14, accent, accentText, this::enter);
    }

    private void addSpaceKey(LinearLayout row, float weight) {
        String text = mode == Mode.ZHUYIN && input.length() > 0 ? "選字" : "空白";
        TextView spaceKey = key(row, text, weight, 15, keyColor, foreground, this::space);
        spaceKey.setContentDescription("空白或選字");
        spaceKey.setTag("space");
    }

    private void modeKey(LinearLayout line, String name, Mode target) {
        boolean active = mode == target;
        TextView view = key(line, name, 1, 14, active ? accent : specialColor,
                active ? accentText : foreground, () -> switchMode(target));
        view.setContentDescription(switch (target) {
            case ZHUYIN -> "九鍵注音選字";
            case ENGLISH -> "英文";
            case NUMBERS -> "數字";
        });
        view.setSelected(active);
    }

    private void switchMode(Mode target) {
        if (target == mode) return;
        voice.cancel();
        commitPending();
        clearInput();
        expanded = false;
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
        if (reading == null) return;
        refreshPersonalEntries();
        choices = engine != null ? engine.suggest(input.toString()) : Collections.emptyList();
        View spacer = root.findViewWithTag("space");
        if (spacer instanceof TextView) ((TextView) spacer).setText(input.length() > 0 ? "選字" : "空白");
        List<Candidate> visible = collectCandidates();
        if (expanded && visible.isEmpty()) {
            expanded = false;
            render();
            return;
        }
        expandButton.setEnabled(!visible.isEmpty());
        expandButton.setAlpha(visible.isEmpty() ? .55f : 1f);
        if (expanded) {
            populateCandidateGrid(visible);
        } else {
            candidates.removeAllViews();
            candidateScroll.scrollTo(0, 0);
            for (Candidate candidate : visible) addCandidate(candidates, candidate, false);
        }
    }

    private List<Candidate> collectCandidates() {
        List<Candidate> visible = new ArrayList<>();
        if (exactKey >= 0) {
            reading.setText("指定注音或輸入數字");
            String symbols = ZhuyinEngine.GROUPS[exactKey];
            for (int i = 0; i < symbols.length(); i++) {
                char symbol = symbols.charAt(i);
                visible.add(new Candidate(String.valueOf(symbol), "指定注音 " + symbol, () -> append(symbol), false));
            }
            String number = Integer.toString(exactKey);
            visible.add(new Candidate(number, "輸入數字 " + number, () -> insert(number), false));
            visible.add(new Candidate("取消", null, () -> {
                exactKey = -1;
                updateCandidates();
            }, false));
            return visible;
        }
        if (input.length() == 0) {
            reading.setText(engine != null ? "" : dictionaryError ? "詞庫無法載入" : "正在載入離線詞庫");
            return visible;
        }

        String symbols = ZhuyinEngine.symbolsForSingleKey(input);
        for (int i = 0; i < symbols.length(); i++) {
            String symbol = symbols.substring(i, i + 1);
            visible.add(new Candidate(symbol, "直接輸入 " + symbol, () -> {
                clearInput();
                commit(symbol);
                updateCandidates();
            }, false));
        }
        String tokens = input.toString();
        if (!choices.isEmpty()) {
            reading.setText(ZhuyinEngine.displayReading(choices.get(0).reading()) + "　·　" + tokens);
        } else if (!symbols.isEmpty() || engine == null) {
            reading.setText(tokens);
        } else {
            reading.setText(tokens + "　沒有相符的字詞");
        }
        for (ZhuyinEngine.Choice choice : choices) {
            String description = choice.word() + "，" + ZhuyinEngine.displayReading(choice.reading());
            visible.add(new Candidate(choice.word(), description, () -> select(choice), choice == choices.get(0)));
        }
        return visible;
    }

    private void populateCandidateGrid(List<Candidate> visible) {
        candidateGrid.removeAllViews();
        int columns = getResources().getConfiguration().screenWidthDp >= 550 ? 6 : 4;
        for (int start = 0; start < visible.size(); start += columns) {
            LinearLayout row = horizontal();
            candidateGrid.addView(row, new LinearLayout.LayoutParams(-1, dp(Math.max(42, rowHeight))));
            for (int col = 0; col < columns; col++) {
                int index = start + col;
                if (index < visible.size()) addCandidate(row, visible.get(index), true);
                else row.addView(new View(this), new LinearLayout.LayoutParams(0, -1, 1));
            }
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

    private void addCandidate(LinearLayout parent, Candidate candidate, boolean grid) {
        TextView view = label(candidate.text(), 21, candidate.primary() ? accentText : foreground);
        view.setPadding(dp(grid ? 4 : 10), 0, dp(grid ? 4 : 10), 0);
        if (grid) {
            view.setMaxLines(2);
            view.setEllipsize(android.text.TextUtils.TruncateAt.END);
        } else {
            view.setMinWidth(dp(43));
        }
        if (candidate.description() != null) view.setContentDescription(candidate.description());
        view.setBackground(keyBackground(candidate.primary() ? accent : keyColor));
        view.setOnClickListener(v -> candidate.choose().run());
        view.setFocusable(true);
        LinearLayout.LayoutParams size = grid
                ? new LinearLayout.LayoutParams(0, -1, 1)
                : new LinearLayout.LayoutParams(-2, -1);
        size.setMargins(dp(2), dp(2), dp(2), dp(2));
        parent.addView(view, size);
    }

    private void append(char token) {
        exactKey = -1;
        if (input.length() < ZhuyinEngine.MAX_INPUT) input.append(token);
        updateCandidates();
    }

    private void addTone(char tone) {
        if (input.length() == 0) {
            exactKey = -1;
            commit(String.valueOf(tone));
            updateCandidates();
            return;
        }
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
        if (expanded) {
            expanded = false;
            render();
        } else {
            updateCandidates();
        }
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
        exactKey = -1;
        commit(text);
        updateCandidates();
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
