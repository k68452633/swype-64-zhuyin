# 九鍵注音

Android 8.0 以上的離線鍵盤，目標 Android 16（API 36）。

- 注音模式沿用舊版的注音分組與按鍵位置。短按代表這組符號之一，可連按多組組成詞，再點候選選字。底排保留與舊版相同的 0 號分組。
- 可省略聲調。直接點一至四聲或輕聲可篩選剛輸入的音節。長按分組，可從候選列指定一個注音符號或直接輸入數字。
- 預設顯示台灣繁中注音。有英文 QWERTY 與數字鍵盤。英文使用逐鍵輸入，英文 Shift 可連按兩次鎖定大寫。
- 文字欄位沒有輸出前，讀音和候選只存在鍵盤內。點候選或在輸入中按空白即可送出。密碼欄位預設英文或數字。
- 鍵盤不要求網路、簡訊、麥克風或聯絡人權限。

APK 安裝完成後，開啟「九鍵注音」，按「開啟輸入法設定」啟用，再按「切換到九鍵注音」。可以在同一頁直接試打。

## 建置

需要 JDK 17 以上、Android SDK Platform 36、Build Tools 36.0.0，以及 Bash 與 zip。設定下列環境變數後執行 `./tools/build-apk.sh`。可將輸出資料夾作為第一個參數，預設為 `out`。

| 變數 | 值 |
|---|---|
| `JAVA_HOME` | JDK 安裝路徑 |
| `ANDROID_SDK_ROOT` | Android SDK 路徑 |
| `KEYSTORE` | 自行建立的 APK 簽章金鑰庫路徑 |
| `SIGNING_ALIAS` | 金鑰別名 |
| `SIGNING_PASSWORD` | 金鑰庫密碼，透過環境變數提供 |

若 SDK 不採標準目錄結構，可另外設定 `ANDROID_BUILD_TOOLS` 和 `ANDROID_PLATFORM`。Android 要求同一套件的更新使用相同簽章，請保留自己的金鑰。

## 離線詞庫

`dictionary/upstream` 收錄新酷音詞庫原始 CSV，授權為 LGPL-2.1-or-later。完整授權見 `dictionary/COPYING`。如修改 CSV，可執行 `python3 tools/build-dictionary.py` 重新產生 `app/src/main/assets/lexicon.tsv`。

來源為 [libchewing-data](https://codeberg.org/chewing/libchewing-data)。候選排序以詞頻及目前輸入的注音與聲調計算，與舊版 Swype 的選字排序會有差異。
