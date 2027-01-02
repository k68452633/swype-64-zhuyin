# Swype 64位元版 V24 · 2.4.0

版本代碼 1081624。維持 tw.nine.modern 獨立套件，與 V23 使用相同簽章。安裝 Swype-64-V24.apk 即可更新，請勿先解除安裝。

## 本次調整

只有左側選音區的五個聲調符號「ˉ、ˊ、ˇ、ˋ、˙」調大。字級上限從 16 dp 改成 19 dp，放大約 19%。沿用原有的單行自動縮放，在空間較小時可縮小以防超框。注音讀音的字級上限仍為 12 dp，標點符號的字級上限仍為 17 sp。聲調的按鍵範圍、鍵盤高度、候選字排序、詞庫和設定都沿用 V23。

## V23 沿用的多字連打修正

V22 的組字流程，每個按鍵位置只留一條得分最高的切分，且每個字額外加 450 分。相同按鍵可以拆成「很多＋人」或「魚叉＋我認」，字數獎勵讓後者超前。V23 將詞頻、切分成本與連續字詞統計一起評分，每個位置最多保留八個不同前綴。候選的讀音由現有詞庫提供，仍要符合使用者指定的音和聲調。保留個人詞典、選字學習、原有的部分選詞和展開清單。連續組字使用的離線統計獨立於上一個已送出詞的個人化排序。

直向九鍵的按鍵位置為第一排 1、2、3，第二排 4、5、6，第三排 7、8、9，底排中央為 0。測試時不需要切換到數字鍵盤。

| 九鍵位置 | 預期首選 |
| --- | --- |
| 86154 | 很多 |
| 8615406 | 很多人 |
| 861540610318 | 很多人都知道 |
| 861549223 | 很多時間 |
| 861544920 | 很多朋友 |
| 208615406 | 有很多人 |

## 測試資料

reports/comparison.tsv 各欄依序是目標詞、按鍵、V22 首選、V23 首選、V23 前三項。116 組自選連打案例均未加入個人詞典或使用個人排序。首選符合目標的案例由 60 增至 112，114 組出現在前三。這批案例參與調整，不能用來估計日常正確率。相同按鍵可能仍有其他合理解讀，例如「好多人」和「許多人」。可選聲調、分段選字或存入個人詞典。tests/phrase-cases.tsv 收錄固定按鍵與 V22 首選，tests/PhraseTest.java 會用當次引擎重新計算結果。Android 測試也會逐鍵送出 8615406，檢查注音、退格、重打、點選、復原和後續連打。

## 離線詞組統計

app/src/main/assets/phrases23.bin 包含 142,134 筆 2 至 6 個字的雜湊及分數。來源與 V16 相同，使用 Tatoeba 中文語料的署名資料及內建常用搭配。授權與署名見 app/src/main/assets/Tatoeba-credits.txt 和 data/model16/SOURCES.md。模型只用於本機，不下載、不上傳打字內容。已包入建置檔，通常不用重新產生。若要重建，請按 data/model16/SOURCES.md 備妥相同 SHA-256 的 full.bz2 和 opencc-python-reimplemented 0.1.7。從 Nine24 根目錄執行以下指令。

```bash
mkdir -p build
python3 data/phrase23/count.py ../data16/full.bz2
python3 data/phrase23/pack.py
sha256sum app/src/main/assets/phrases23.bin
```

發行版統計檔的 SHA-256 為 1a618504effdd9938ff7ca76bf2763d199219935664a004f0d0843f8313b2d06。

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

在解壓縮後的 Nine24 目錄使用 Linux、Bash、JDK 21、Android SDK platform 35、build-tools 35.0.0、ECJ 3.38.0、Python 3 和 zip。提供自己的簽署金鑰與密碼文字檔。原簽署金鑰不包含在此壓縮檔中，其他簽章不能覆蓋已發布的版本。無需 V20 APK、apktool 或 NDK。

```bash
export TOOLS="$ANDROID_HOME/build-tools/35.0.0"
export SDK="$ANDROID_HOME/platforms/android-35/android.jar"
export ECJ="$HOME/tools/ecj-3.38.0.jar"
export KS="$HOME/keys/nine.jks"
export PASSFILE="$HOME/keys/nine.pass"
bash build.sh standalone
python3 tests/verify.py
```

若要核對簽章與圖示，可執行 python3 tests/verify.py ../Swype-64-V23.apk ../com.nuance.swype.oppo_exported.apk。兩個基準 APK 都不需要打包進新版。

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
