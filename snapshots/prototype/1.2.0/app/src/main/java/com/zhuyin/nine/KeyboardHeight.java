package com.zhuyin.nine;

final class KeyboardHeight {
    static final int MIN = 80;
    static final int MAX = 150;
    static final int DEFAULT = 100;
    static final int STEP = 5;
    private static final int VERTICAL_PADDING = 8;

    private KeyboardHeight() {}

    static int clamp(int percent) {
        return Math.max(MIN, Math.min(MAX, percent));
    }

    static int row(int percent, boolean landscape, int screenHeightDp, int overhead, int rows) {
        int preferred = Math.round((landscape ? 39 : 62) * clamp(percent) / 100f);
        if (screenHeightDp <= 0) return preferred;
        int usable = Math.round(screenHeightDp * (landscape ? .86f : .79f));
        int limit = Math.max(30, (usable - overhead - VERTICAL_PADDING) / rows);
        return Math.min(preferred, limit);
    }
}
