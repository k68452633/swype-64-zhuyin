# 九鍵注音 20 · 2.0.0-alpha20

這版將 V19 的離線九鍵移植到獨立的 Android InputMethodService。所有應用程式碼都編譯成 DEX。系統可用 64 位元 ART 執行，不依賴 32 位元原生函式庫。也可由支援 32 位元的系統選用 32 位元程序。設定頁以 Process.is64Bit() 顯示實際程序位元數。設定頁和鍵盤使用同一個程序。

## 安裝與資料

- 請優先安裝 Nine-Zhuyin-20-standalone.apk（tw.nine.modern）。與 V19 並存，不會讀取 V19 的紀錄。可在舊版點「詞典 → 匯出」，再從新版的「個人詞典、匯入匯出與學習設定 → 匯入」選取 TSV。檔案可能包含私人資料，請妥善保存。匯出僅包含個人詞條，沒有常用字排序分數。
- Nine-Zhuyin-20-upgrade.apk 使用 com.nuance.swype.oppo.nine，版本代碼 1081620。這次發行與 Swype-Nine-test19.apk 的簽章相同，會直接取代 V19。請先在獨立版測試並匯出 V19 個人詞典。更新前不要移除 V19 或清除資料。升級版沿用原本的 personal-dictionary.tsv 與 nine-choice-scores-v1。未在實機驗證升級與資料保留，通常無法直接降版。獨立版中新加入的詞條需另外匯出匯入。
- 兩版擇一即可。開啟「九鍵注音 20」，依序按「開啟輸入法設定」及「選擇九鍵注音 20」。更新後可能需要重新啟用，因為服務名稱已更換。請確認頁面顯示「64 位元執行中」。鍵盤高度預設 100%，可調為 80% 到 125%。
- 從九鍵位置依序點 7、2、8、8，應顯示「ㄋㄧ_ㄏㄠ」，再選「你好」。左側是標點與選音，右側為退格、切換和語音輸入。長按注音鍵可滑選單一符號。英文、數字與符號維持原面板順序。若使用獨立版，可點右側「切換」回到 V19。

## 改動與限制

- 新啟動流程與鍵盤容器在 NineIME、NineBoard、Geometry、Bar。直向預設工具列 42 dp，按鍵區 254 dp，中央三欄各 24%，兩側各 14%。按鍵與觸控共用邊界。保留 V19 的 Jade 按鍵圖樣、按壓回饋、雙指先後判定、左側讀音、四欄選字、英數符常用詞與離線預測。圖樣取自本專案舊版，未授予額外散布權利。
- 只提供原本的離線相容組字模式。沒有舊版 Swype 原生引擎、手寫或其他語言模組。未請求網路、聯絡人、錄音權限。點麥克風時會交由系統語音輸入法或外部辨識服務處理，是否連網取決於該服務。
- reports 收錄 JVM 回歸測試、兩個版本的 Robolectric 紀錄、Android 15 畫面和 APK 封裝檢查。Robolectric 使用 JVM 上的應用類別與已封裝資源，模擬 Android 13 和 15，沒有實際在 Android 裝置安裝 APK。測試載入頁面時出現 Invalid ID 0x00000000 訊息，測試未中斷，未確認來源。尚待真機確認系統啟用、語音服務、雙指延遲、各螢幕字型和升級後的資料。請以手上的 V19 為手感比較基準。

## 建置

在解壓縮後的 Nine20 目錄使用 Linux、Bash、JDK 21、Android SDK platform 35、build-tools 35.0.0、ECJ 3.38.0、Python 3 和 zip。提供自己的簽署金鑰與密碼文字檔。原簽署金鑰不包含在此壓縮檔中，其他簽章不能覆蓋已發布的版本。無需 V19 APK、apktool 或 NDK。

```bash
export TOOLS="$ANDROID_HOME/build-tools/35.0.0"
export SDK="$ANDROID_HOME/platforms/android-35/android.jar"
export ECJ="$HOME/tools/ecj-3.38.0.jar"
export KS="$HOME/keys/nine.jks"
export PASSFILE="$HOME/keys/nine.pass"
bash build.sh standalone
bash build.sh upgrade
python3 tests/verify.py
```

只有比對同一簽署者發行的 APK 時，才需將 V19 的 APK 路徑作為 tests/verify.py 的額外參數。

## 重跑測試

安裝 curl、unzip 和 sha256sum。首次執行 Android 測試約需下載 550 MB 的 Robolectric 及 Android 測試檔，下載項目與校驗值在 tests/android/deps.txt。測試框架與測試替身不會打包進 APK。

```bash
bash tests/android/run.sh standalone
bash tests/android/run.sh upgrade
export API="$PWD/build/robo/android-all-13-robolectric-9030017.jar"
bash tests/run.sh
python3 data/dictionary/build-dictionary.py
cmp data/assets/lexicon.tsv app/src/main/assets/lexicon.tsv
```

詞庫直接使用 app/src/main/assets。新酷音上游 CSV 和轉換程式在 data/dictionary，使用 ExcludedHan 的排除清單。預測資料生成說明在 data/model16/SOURCES.md。授權與來源見 app/src/main/assets 下的文字檔。
