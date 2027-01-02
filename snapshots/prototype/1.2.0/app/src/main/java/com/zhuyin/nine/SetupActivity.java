package com.zhuyin.nine;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class SetupActivity extends Activity {
    @Override
    public void onCreate(Bundle savedState) {
        super.onCreate(savedState);
        ScrollView scroll = new ScrollView(this);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(24), dp(22), dp(24), dp(26));
        scroll.addView(column);
        scroll.setClipToPadding(false);
        applySystemBarInsets(scroll);
        setContentView(scroll);

        TextView title = text("九鍵注音", 32);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        add(column, title, 0);
        add(column, button("開啟輸入法設定", () ->
                startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))), 20);
        add(column, button("切換到九鍵注音", () ->
                getSystemService(InputMethodManager.class).showInputMethodPicker()), 4);
        add(column, button("管理個人詞典", () ->
                startActivity(new Intent(this, DictionaryActivity.class))), 4);
        add(column, text("單按一個九鍵按鍵，該組注音會排在候選列前面。點選即可直接輸入符號，連按可組字。", 16), 16);
        add(column, text("試打「你好」：依序按 ㄇㄋㄜㄝ → ㄍㄐㄞㄧ → ˇ → ㄏㄒㄠㄩ 兩次 → ˇ。", 15), 10);

        EditText demo = new EditText(this);
        demo.setHint("在這裡試打");
        demo.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        demo.setGravity(Gravity.TOP);
        demo.setMinLines(2);
        demo.setSaveEnabled(false);
        demo.setId(View.generateViewId());
        add(column, demo, 14);
        add(column, text("鍵盤上方可調整高度、開啟語音和切換輸入法。語音使用 Android 的辨識服務。", 14), 10);
        column.setFocusableInTouchMode(true);
        column.requestFocus();
    }

    static void applySystemBarInsets(View root) {
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(android.view.WindowInsets.Type.systemBars());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            } else {
                view.setPadding(0, insets.getSystemWindowInsetTop(), 0, insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
    }

    private TextView text(String value, int size) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        return view;
    }

    private Button button(String name, Runnable action) {
        Button button = new Button(this);
        button.setText(name);
        button.setAllCaps(false);
        button.setOnClickListener(view -> action.run());
        return button;
    }

    private void add(LinearLayout column, View view, int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(top);
        column.addView(view, params);
    }

    private int dp(int size) {
        return Math.round(size * getResources().getDisplayMetrics().density);
    }
}
