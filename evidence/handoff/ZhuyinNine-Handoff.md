> 歷史交接原文；移除私人檔案連結，其他歷史描述保留，不能當成最新規格。

# 九鍵注音 Android 專案交接報告

交接日期 2026-12-12（台灣時間）。目前基線為 **九鍵注音 1.3.0**。使用者希望有一個可在現代 Android 使用的繁體中文九鍵注音鍵盤，沿用舊版 Swype for OPPO 的按鍵分組和操作位置，並提供英文、數字模式及指定的輔助功能。

## 開始接手

解壓 **ZhuyinNine-source-1.3.0.zip**，進入其中的 `ZhuyinNine/`。同一工作環境有最新專案時，也可從 `keyboard/` 接續。以下連結可供下一個對話讀取或下載。

| 用途 | 檔案 |
|---|---|
| 修改與建置用的完整專案 | ZhuyinNine-source-1.3.0.zip（私人保存檔） |
| 目前的已簽章安裝包 | ZhuyinNine-1.3.0.apk（私人保存檔） |
| 使用者指定的 Swype 鍵位參考 | 使用者附件.png（私人保存檔） |
| 最後一版由使用者確認五項功能正常的 APK | ZhuyinNine-1.2.0.apk（私人保存檔） |

專案以 Java 實作 Android 系統輸入法，使用原生 View。套件名稱 `com.zhuyin.nine`，Manifest 內 `versionName=1.3.0`、`versionCode=4`、`minSdkVersion=26`、`targetSdkVersion=36`。畫面採本專案的綠色系與深色主題。Swype 參考圖用於鍵位與輸入流程，詞庫採新酷音資料，候選排序會有差異。

## 1.3.0 介面與已定案的操作

- **左欄**為四個直接輸入鍵，從上到下是 `，`、`。`、`？`、`！`，橫跨中央三列。
- **中央**維持下表的注音字母分組。單按一個分組，該組原始符號在候選列最前面。點符號直接送出，續按分組則組字。長按分組可指定單一注音加入組字，或直接輸入該組數字。
- **右欄**從上到下為刪除、語音及「切換」。此處的「切換」開啟 Android 系統輸入法清單。
- **底排**依序為 `?123`、`中/EN`、`ㄈㄌㄡㄖ`、空白／選字、換行／欄位動作。`中/EN` 進入英文 QWERTY，英文和數字模式可按「注音」返回。
- **上方**有高度控制、讀音提示、候選列與聲調列。高度滑桿為 80%–150%，每格 5%，會儲存並按螢幕高度限制實際尺寸。候選列右側的「展開」以可捲動的多列格狀候選顯示，選字或按「收合」回到九鍵。展開時，刪除、語音和系統輸入法切換可在上方找到。

| 第一欄 | 第二欄 | 第三欄 |
|---|---|---|
| 1　ㄅㄉㄚ | 2　ㄍㄐㄞㄧ | 3　ㄓㄗㄢㄦ |
| 4　ㄆㄊㄛ | 5　ㄎㄑㄟㄨ | 6　ㄔㄘㄣ |
| 7　ㄇㄋㄜㄝ | 8　ㄏㄒㄠㄩ | 9　ㄕㄙㄤㄥ |

曾在 1.1.0 提供獨立的「ㄅㄆ」符號鍵盤。使用者後來指定以同一組九鍵直接選符號，從 1.2.0 起採上面的單按候選流程。組字時，聲調鍵短按用於篩選，長按可直接送出聲調。無組字時，點聲調直接輸出。

## 原始碼位置

下列 Java 類別位於 `app/src/main/java/com/zhuyin/nine/`。

| 功能 | 檔案與入口 |
|---|---|
| 輸入法視圖、鍵位、按鍵動作、候選與送字 | `KeyboardService.java`。位置從 `renderZhuyin()`、`renderZhuyinBottom()`、`renderToolbar()` 改。候選由 `collectCandidates()` 產生，由 `updateCandidates()` 更新。標點沿用 `insert()`，先處理待輸入的組字再送出標點。 |
| 九鍵分組與選字 | `ZhuyinEngine.java` 的 `GROUPS`、`symbolsForSingleKey()` 與 `suggest()`。引擎用數字分組與聲調過濾，完整匹配的自訂詞排在內建詞之前。單按一組的原始符號優先顯示由鍵盤視圖負責，空白鍵仍從文字候選選字。 |
| 高度計算與儲存 | `KeyboardHeight.java` 計算高度與螢幕限制。數值儲存在 `KeyboardService.java` 使用的 `keyboard` SharedPreferences，名稱 `height_percent`。 |
| 自訂詞、匯入／匯出 | `DictionaryActivity.java` 管理畫面與系統檔案選擇器，`PersonalDictionary.java` 處理格式，`DictionaryStore.java` 以 `AtomicFile` 寫入 App 私有的 `personal-dictionary.tsv`。格式為 UTF-8 TSV，欄位依序為「詞彙」、「注音」，音節間用空白，標題列可省略。匯入合併，同詞同音去重，格式錯誤保留既有詞庫。 |
| 語音 | `VoiceInput.java` 包裝 Android `SpeechRecognizer`，`VoicePermissionActivity.java` 負責首次麥克風授權。中文為 `zh-TW`，英文為 `en-US`。支援時優先使用裝置端服務，系統備援服務可能連線。首次授權後回到原欄位，再按一次語音。 |
| App 啟用入口與詞庫資源 | `SetupActivity.java` 是啟用、切換、個人詞典與試打頁。IME 註冊在 `app/src/main/AndroidManifest.xml` 與 `app/src/main/res/xml/input_method.xml`。內建詞庫是 `app/src/main/assets/lexicon.tsv`，由 `tools/build-dictionary.py` 從 `dictionary/upstream/` 的資料產生，授權附在專案中。 |

## 建置與覆蓋安裝

需要 JDK 17 以上、Android SDK Platform 36、Build Tools 36.0.0、Bash 與 `zip`。專案附 shell 建置腳本，建置不依賴 Gradle。從壓縮檔解壓出的專案根目錄執行下列指令。

```bash
export JAVA_HOME=/path/to/jdk
export ANDROID_SDK_ROOT=/path/to/android-sdk
export KEYSTORE=/path/to/release-keystore
export SIGNING_ALIAS=release-alias
# 先安全地設定 SIGNING_PASSWORD 環境變數
bash tools/build-apk.sh out
```

- 可用 `ANDROID_BUILD_TOOLS` 與 `ANDROID_PLATFORM` 指向非標準安裝位置。產物是 `out/ZhuyinNine-<versionName>.apk`。
- 同一工作環境若仍有原建置設定，可從原工作目錄執行 `bash .build-tools/build-local.sh`。它會使用原有工具鏈和簽章設定，輸出到 `deliverables/`。
- 要覆蓋使用者已安裝的版本，維持 `com.zhuyin.nine`，使用同一套簽章憑證，並在新一版上調 version code。基線是 4。原始碼 ZIP 沒有私鑰、密碼或 SDK。若新對話取得的是全新工作環境，需確認是否能取得原本的簽章設定。若改用不同簽章且需要重裝，先匯出現有個人詞典。
- 透過 `apksigner verify --print-certs` 可比對公開憑證。1.2.0 與 1.3.0 的憑證 SHA-256 相同，為 `fffaa47435cdbd50c76268aad4625aad5ec51818826c4f818b516b20ab8b5650`。

## 驗證狀態與下一次驗收

| 狀態 | 證據與界線 |
|---|---|
| 使用者確認 | 在 1.2.0 的手機使用中，鍵盤高度、直接輸入注音、語音輸入、切換輸入法、展開候選都正常。 |
| 1.3.0 已驗證 | APK 建置、版本、簽章與 ZIP 完整性。宿主端測試驗證三欄與底排的按鍵配置、四個標點的輸出路徑、37 個注音分組、組字、聲調、高度計算、個人詞典匯入匯出與候選排序。 |
| 1.3.0 待驗證 | 新排版的手機顯示、觸控區與調高後的實際效果尚未取得使用者回饋。前次環境中的 Android 模擬器曾開機逾時。宿主端測試不涵蓋 Android 原生排版或真實錄音。 |

後續在手機驗收時，可覆蓋安裝、開啟 App 的「在這裡試打」，檢查左右欄與底排，再確認下列操作。

1. 按 `ㄅㄉㄚ`，候選列開頭依序有 `ㄅ ㄉ ㄚ`，點 `ㄅ` 直接插入。
2. 依序按 `7 → 2 → ˇ → 8 → 8 → ˇ` 組出「你好」。展開候選選字，再點左欄標點。
3. 調高度並重新開啟鍵盤，確認數值保留。測右欄刪除、語音與系統切換，以及底排中英和數字切換。
4. 建立一筆自訂詞，確認候選優先與匯出後再匯入可去重。

### 檔案 SHA-256

| 檔案 | SHA-256 |
|---|---|
| `ZhuyinNine-1.3.0.apk` | `020649becd87899abdeb0589e3513c4e97feb3f5ad3606db75b47a4f23781cec` |
| `ZhuyinNine-source-1.3.0.zip` | `50a442437a7ff48ab15d78f9d9dc51de91528bc08718204877b7f55c154136fb` |

## 可貼到下一個對話的開場訊息

> 請先讀附件的《九鍵注音 Android 專案交接報告》，再解壓 `ZhuyinNine-source-1.3.0.zip`，以 1.3.0 為開發基線。以我接下來列出的修改為範圍，完成後建置 APK 與更新的原始碼 ZIP，並註明實際驗證的項目。若目標是覆蓋我手機上的版本，先核對套件名稱、version code 與原版簽章設定。
