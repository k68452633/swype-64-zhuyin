# Swype 64位元版 V22 · 2.2.0

個人修改版，版本代碼 1081622。自 V22 起只發行 tw.nine.modern 獨立版。沿用 V21 的 Java 輸入法服務、按鍵配置和離線詞庫，不含原生 .so，執行位元數以主頁顯示為準。

## 更新方式

Swype-64-V22.apk 與 V21 獨立版具有相同的套件名稱和簽章，可直接更新，不需移除應用程式或清除資料。若原先使用 V21 升級版，請先在舊版匯出個人詞典及學習紀錄，安裝獨立版後啟用並分別匯入。兩個套件不共用資料。

本版將應用程式、系統輸入法及設定頁標題改為 Swype 64位元版。五種解析度的啟動圖示直接取自使用者提供的原 APK，已按位元組比對。未變更輸入、設定、震動或資料格式。尚未在 Sony 手機實際測試桌面顯示。

## 現有功能

- 功能列依序為 A1 貼上、EN、123、B1 設定、C1 收起。按鍵高度和中文九鍵位置不變。英文模式的 EN 會顯示「注音」。數字模式不重複執行 123。組字和聯想時保留候選列。
- 選錯字時，在 15 秒內點左側彎箭頭，恢復最近一次選字前的按鍵與聲調，撤銷該次個人排序計分。也可在逐字選到一半時使用。繼續輸入、切換欄位或移動游標會取消復原。空白鍵連續接受多個候選時只保留最後一步。編輯器須支援讀取游標位置與設定組字範圍。一般退格仍逐字刪除。
- 智慧上下文選字預設開啟。利用剛選的中文詞和本機 22,994 組聯想資料，搭配先前手動選字的統計重排相符候選。試選「吃」再依序按位置 0、3，查看「飯」的排序。篩選聲調和個人詞典優先規則保留。學習功能可獨立關閉。上下文功能關閉時仍可沿用原有的按鍵頻率排序。
- 「設定」可調整鍵盤高度、常用字學習、上下文、復原及按鍵震動。震動預設關閉，另有輕、中、強三段，可試震。震感取決於手機、系統觸控震動設定與省電模式。
- 「設定 → 個人詞典」管理中英文常用詞，沿用 TSV。「設定 → 學習紀錄」可另存或還原 .n9learn。換手機時請分別備份兩種檔案。請在新手機上先匯入詞典，再還原排序紀錄。還原學習紀錄會先檢查格式、長度、筆數及 SHA-256，確認後才取代目前紀錄，保留個人詞典與開關。還原不會合併新舊分數。
- 最多保留 1,024 筆一般與上下文排序統計。雜湊識別碼、選用次數和最近使用序號存在本機。排序備份不含輸入全文、個人詞典及密碼，檔案未加密，請妥善保管。密碼欄及要求停用學習的欄位不啟用個人排序、上下文或選字復原。
- 沿用的權限只有 VIBRATE。鍵盤本身沒有網路、錄音或讀取聯絡人權限。中文語音由手機已安裝的語音服務處理，是否連網取決於該服務。

## 驗證範圍

reports 下有 JVM 邏輯與手勢測試、Android 13／15 Robolectric 測試紀錄、畫面和簽署檢查。Android 測試使用 JVM 類別及 APK 資源，涵蓋鍵位、設定、備份與還原確認、選字復原、游標變更、詞庫及切換面板。模擬載入 Activity 時有 Invalid ID 0x00000000 訊息，測試沒有中斷，未確認來源。真機安裝、觸感、系統檔案選擇器和不同 App 的編輯框行為仍需實機驗證。按鍵圖樣沿用使用者提供的舊版資源。

## 建置

在解壓縮後的 Nine22 目錄使用 Linux、Bash、JDK 21、Android SDK platform 35、build-tools 35.0.0、ECJ 3.38.0、Python 3 和 zip。提供自己的簽署金鑰與密碼文字檔。原簽署金鑰不包含在此壓縮檔中，其他簽章不能覆蓋已發布的版本。無需 V20 APK、apktool 或 NDK。

```bash
export TOOLS="$ANDROID_HOME/build-tools/35.0.0"
export SDK="$ANDROID_HOME/platforms/android-35/android.jar"
export ECJ="$HOME/tools/ecj-3.38.0.jar"
export KS="$HOME/keys/nine.jks"
export PASSFILE="$HOME/keys/nine.pass"
bash build.sh standalone
python3 tests/verify.py
```

若要核對簽章與圖示，可執行 python3 tests/verify.py ../Nine-Zhuyin-21-standalone.apk ../com.nuance.swype.oppo_exported.apk。兩個基準 APK 都不需要打包進新版。

## 重跑測試

安裝 curl、unzip 和 sha256sum。首次執行 Android 測試約需下載 550 MB 的 Robolectric 及 Android 測試檔，下載項目與校驗值在 tests/android/deps.txt。測試框架與測試替身不會打包進 APK。

```bash
bash tests/android/run.sh standalone
export API="$PWD/build/robo-standalone/android-all-13-robolectric-9030017.jar"
bash tests/run.sh
python3 data/dictionary/build-dictionary.py
cmp data/assets/lexicon.tsv app/src/main/assets/lexicon.tsv
```

詞庫直接使用 app/src/main/assets。新酷音上游 CSV 和轉換程式在 data/dictionary，使用 ExcludedHan 的排除清單。預測資料生成說明在 data/model16/SOURCES.md。授權與來源見 app/src/main/assets 下的文字檔。
