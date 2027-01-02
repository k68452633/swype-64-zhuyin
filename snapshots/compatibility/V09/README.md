# Swype 九鍵測試 09

原始檔 com.nuance.swype.oppo_exported.apk 的 SHA-256 為 9d91d31b317386c4436d67d41f68e5f5328868342b422b347a27669b3f3ce268。這份補丁不含原版程式、簽署金鑰或個人詞典。應用程式 ID 為 com.nuance.swype.oppo.nine。保留原生 armeabi 引擎，沒有加入 64 位元支援。原始授權、裝置和簽章相容性尚未實測。

## 09 四排數字鍵盤與語音輸入

沿用 08 版的套件名稱和簽章，版本碼 1081609。安裝後請勾選「離線相容組字」。本版沒有修復舊版引擎無法輸入的問題。

### 數字鍵盤

點「123」或「?123」開啟。維持原鍵盤總高度，拿掉左邊的分類欄和 08 版最下方的工具列。四排主鍵依序為「, 1 2 3」、「. 4 5 6」、「? 7 8 9」、「! * 0 #」。右側由上至下為退格、麥克風、Swype 圖示和編輯器動作。數字面板的 Swype 圖示開啟輸入法選擇器。最左下角保留「中」，和「!」分用第一欄寬度，讓星號、零、井號對齊上方數字。按「中」回到九鍵，上方 EN 可切換英文。為手機版系統數值欄位更新 kbd_num.xml，這類欄位由應用程式限定可輸入字元，因此沒有另外放「中」。電話與數字密碼專用版面未更改。

### 中文麥克風

保留九鍵右側第二排的「切換」鍵 6998。正下方第三排換為 Jade 麥克風圖示，使用獨立鍵碼 6999，避開舊版語音引擎。點擊時如有組字，先套用首選候選。建議先選好要保留的字。中文與數字鍵請求 zh-TW，英文鍵請求 en-US。

Android 9 以上優先切換到使用者已啟用的系統語音輸入法。沒有合適的服務時，離線模式會嘗試啟動系統語音辨識視窗。辨識後回到原欄位按「插入語音」或「取消」，待插入文字只留在程序記憶體，逾 60 秒清空。沒有可用服務時會提示。密碼欄位不啟動語音。APK 沒有新增網路或錄音權限，外部語音服務可能自行連網。

### 驗證與限制

完成簽章、對齊、封裝資源與 DEX 檢查。測試涵蓋四排鍵位與對齊、語音語系優先順序、密碼欄位、720 個座標、1,397 種讀音、預覽、反白及英文排列。尚未在 XQ-DQ72 實測語音服務、畫面或按鍵。驗收可在一般文字欄依序輸入 123456789*0#，測試左側標點、退格、按「中」返回、按「切換」與下方麥克風各一次。語音使用一般測試句即可。APK SHA-256 為 55649b84d1bf0a29ef34834781cbe4a19aa4c50bd94ab7e04239527eaceaf9e4。

## 歷史版本 08 按鍵反白、行內組字、英文字母排列與高度

沿用 07 版套件名稱和簽章，版本碼 1081608。可覆蓋安裝。請勾選「離線相容組字」，原版組字引擎無法輸入的問題尚未處理。

- 主鍵盤沿用已驗證的 Java 鍵位判定。按下時設定原鍵帽的 pressed 狀態，移動時只更新前後兩鍵。放開後保留約 55 毫秒，下一次觸碰、取消和收起時會清除。沒有重新啟用會走進舊核心的原版手勢路徑。
- 以首選候選的讀音推算目前按鍵，依錄影用底線分隔音節，僅顯示手動指定的聲調。按 7、2、8、8 顯示 ㄋㄧ_ㄏㄠ，選「你好」後取代預覽。左欄選音、聲調、退格及選部分字時同步更新。保留單鍵注音輸入。系統提供的 InputConnection 負責組字，未在密碼及非文字欄位顯示行內預覽。部分應用程式會自行處理組字範圍和底線，移動游標或切換欄位前建議先選字。
- EN 使用原 APK 的 Jade 鍵帽和圖示。按參考畫面的 QWERTY 排列，第二排左右各留約 5%，第三排兩側為 Shift 和退格。底列依序為輸入法選單、?123、中En、逗號、空白、句點、麥克風、編輯器動作鍵。短按 Shift 切換下一字母大小寫，長按英文字母可輸入右上角副符號。麥克風鍵嘗試切換到已啟用的系統語音輸入法，找不到時開啟輸入法選單。本版沒有新增錄音權限。仍採離線單點輸入，英文預測和滑行未恢復。
- 依相同截圖比例，按鍵區由約 384 像素調到約 460 像素。調整直向預設倍率為 1.2，沿用原版高度計算。已另存的高度設定優先，保持候選列及橫向高度不變。英文和數字面板跟隨主鍵盤實際高度。

已在 JVM 模擬預覽替換、讀音與五聲、刪除、部分選字及密碼欄位判定。已用解碼後的 DEX 驗證按鍵反白、720 個座標測點、跨 DEX 介面、資源、套件和簽章。沒有 Android 實機量測。請比較鍵盤上緣、按下和移動時反白、快速連打、左欄篩音、單獨注音、候選取代、英數切換及刪除。若有異常請提供非敏感試打畫面。APK SHA-256 為 776e47ab4ec9b410628be4fa5be1c0f9eafe67041831345cf037db5723d47ea7。

## 歷史版本 07 左側選音與聲調

Sony XQ-DQ72 Android 13 回報 06 版勾選「離線相容組字」已能打字。取消勾選後無法輸入，當次沒有閃退。07 使用相同應用程式 ID 及簽章，版本碼 1081607。請保持勾選，若 06 最後關閉此選項，更新後請重新勾選並重新開啟試打欄。未修改原生引擎，未修復未勾選時的輸入問題。

空閒時保留原版標點。開始組字，左側原標點欄切換為可上下捲動的讀音清單。讀音下方另有五聲。點讀音會篩選上方候選並讓左欄直接顯示 ˉ ˊ ˇ ˋ ˙。可以直接選字，也可點聲調再選字。點上方帶回轉箭頭的讀音可重選。連打多個音節時，選定前一音節的聲調後會移往尚未指定的音節。可先鎖定讀音再繼續按九鍵。選完全部候選或刪空後恢復標點。上方單鍵注音和原來的聲調按鈕保留。詞序依離線詞庫和個人詞典而定。

驗收時按鍵角落數字 2、9、8、2、6，應有「更新」和「迎新」。點左側「ㄍㄥ」後查看「更新」，按上方「ㄍㄥ ↶」改選「ㄧㄥ」後查看「迎新」。再測 7、1，點「ㄇㄚ」後分別選五聲，可找到媽、麻、馬、罵、嗎。若左欄未出現，組字時截取鍵盤畫面，並檢查重新整理診斷中的「左側讀音欄」狀態。

ReadingRail 是原垂直標點元件的同層 ScrollView，僅組字期間暫時隱藏原元件。Reading 將選定的讀音和音節邊界保留在組字緩衝區。ZhuyinEngine 在候選截斷前套用條件，另查最多三鍵的單音節讀音。Local 負責更新左右欄。新功能沿用離線個人詞典，不變更匯入匯出格式。仍有 36 個內部輸入單位的上限，每個鎖定音節的邊界或聲調占一個位置。

已通過離線模擬測試，含詞庫 1,397 種單音節含聲調讀音、多音節保留、個人詞典、重選與退格。已檢查封裝的版面資源、簽章、觸控判定與跨 DEX 介面。尚未在 Android 實機驗證左欄顯示和捲動。APK SHA-256 為 6f9a420a1b8ac69e247e3050e363b4bc91ff9d954cd22ac5c8ac79b47eddac17。

## 歷史版本 06 按鍵位置判定修正

05 版在 Xperia XQ-DQ72、Android 13 勾選離線相容組字時，13:09:10 出現 SIGSEGV。堆疊中 libSwypeCore.so 的 0x74d1c 落在 xt9input::data::getKeyIndexByTap，上一層 0x74d6d 對應呼叫位置。沒有暫存器或完整堆疊，無法判斷核心物件為何失效。05 版的 nineSend 在呼叫 Local.send 前先以虛擬方法取得鍵位，實際會進入 InputView.getKeyIndices，再由 KeyboardManager 呼叫 XT9CoreInput。先前的模擬測試未涵蓋這個步驟。

06 版以目前顯示的 mKeys 和原版 Key.isInside 進行座標判定，跳過隱藏和空白項目。舊版 XT9CoreInput.getKeyIndexByTap 入口回傳 -1，保留 JNI 方法宣告供註冊。離線組字和原組字模式都套用新判定，觸控容錯範圍可能改變。未修改 05 版的原生程式庫，其他功能仍可能載入或使用原生核心，也未變更原版授權。沿用 05 的套件名稱與簽章，版本碼 1081606。

先勾選離線相容組字，依序點第一鍵、選 ㄅ、按退格、輸入 72ˇ88ˇ 並選「你好」，測試標點、英數、空白、換行與收起後重開。重新整理診斷可查看「按鍵範圍判定」和「離線注音」。兩欄僅在目前程序中記錄是否曾成功，重啟程序後會清空，未保存按鍵內容和座標。若發生閃退，區分「更新前」與「本版」的時間與紀錄。

已驗證簽章、對齊、跨 DEX 介面和封裝後的程式。check6.py 會從拆開的 APK 檢查兩個 DEX 均沒有呼叫 common_getKeyIndexByTap 的指令，並解譯兩個按鍵判定方法。採用手機版 XML 的欄寬比例和四種模擬尺寸，測試 20 格各 9 點，共 720 點，另測隱藏鍵與空陣列等情況。這些測試未在 Android 裝置上執行。APK SHA-256 為 36907d834b4727135023f3a8a60041cac455a1ba4c338ca5b1828199c2e1edd7。

## 歷史版本 05 離線相容組字與原生崩潰診斷

Sony XQ-DQ72 Android 13 使用者回報 04 可輸入標點，其餘無反應或閃退。原生程式崩潰代碼 5 與上版 Java 例外不同。未取得確切失敗函式。05 是替代按鍵處理和診斷版，原生引擎本身未修復。最低 Android 8，target 33，沿用 04 套件、簽章及原生程式庫。原生函式庫仍會在初始啟動及其他生命週期載入。

預設勾選離線相容組字。保留 Swype 原版九鍵版面，透過 Tap、InputView.nineSend 和 Local.send 直接接收單點，移交獨立組字引擎，略過舊按鍵處理。單鍵先選注音符號，水平捲動可查看更多候選字，聲調鈕可選聲調。EN、123 開啟單點鍵盤，按返回收起。相容模式沒有滑行、長按、連刪和 Swype 預測，詞序可能不同。中文詞典由「詞典」管理，匯入匯出為 UTF-8 TSV，詞彙與讀音以 Tab 分欄，多音節以空白切開。與原版 UDB/DLM 分開保存，不自動遷移。新酷音詞庫與授權見 assets，原始資料及轉換器見 dictionary。離線引擎程式改編自先前的 ZhuyinNine 1.3.0。

取消勾選後重新開啟試打欄會改回原處理流程，可能再次閃退。若 Android 提供本套件原生崩潰紀錄，診斷頁顯示最近可用的一次，並標示更新前或本版。Trace 只輸出訊號、預設錯誤類別、程式庫名稱與相對位置，不輸出記憶體、輸入內容或原始報告。無系統堆疊就無法據此定位。
參考 https://developer.android.com/reference/android/app/ApplicationExitInfo 和 https://android.googlesource.com/platform/system/core/+/refs/heads/main/debuggerd/proto/tombstone.proto

建議測試「ㄅ」、72ˇ88ˇ 選你好、退格、空白、英數、左右標點、收起並重新叫出。已驗證打包內容、簽章、十組鍵位、模擬觸控與組字、詞彙讀寫、模擬原生紀錄解析和跨 DEX 方法。未在 Android 實機執行。APK SHA-256 為 d434dec1c0177e83129c01ac1e67bb44bf4b55e27568bd93ae3a16c8b58d1e6d。

## 歷史版本 04 聯絡人同步例外修正

03 在 Sony XQ-DQ72 Android 13 出現 SecurityException。實機診斷堆疊由 IME$8.run 第 3167 行進入 IMEApplication.startScrapingServices、startScraperContacts，最後在 SyncDataProviderManager.addProviderInternal 第 65 行註冊聯絡人監聽時失敗。此工作在鍵盤關閉時排程。此紀錄能確認一次背景例外，仍須實機檢查是否另有按鍵問題。

04 移除關閉時啟動外部資料同步的呼叫，停用聯絡人、Android 系統詞典及簡訊通話紀錄自動匯入，保留本機 UDB、DLM 和檔案匯入匯出。未增加任何權限。預設恢復 Swype 原本的觸控方式，可在診斷頁另行開啟單點相容模式。04 使用 nine-state4 和 nine-error4 記錄本版狀態，系統顯示的程序結束代碼仍可能來自上一版。

覆蓋安裝後先試打「你好」、刪除及切換英文，再收起鍵盤並重新叫出，重複數次。若再次出錯，重新整理診斷並檢查最近一次例外與時間。已反組譯成品核對失敗路徑已移除，未在手機實測。APK SHA-256 為 4a122cbbe95cde3ae66d9db26ae404e60a978eb207f8f577bedda07a300e7b45。

## 歷史版本 03 觸控相容測試

使用者在 Sony XQ-DQ72 Android 13 確認 02 可顯示鍵盤，切換輸入法、匯入、匯出與收起可操作。按鍵區閃退，尚無裝置例外堆疊，無法確定根因。

03 預設開啟單點相容模式。Tap.route 只處理主觸點放開，交給 InputView.nineSend，使用原鍵位、detectAndSendKey 和組字引擎。跳過舊觸控辨識、預覽、按下回饋、長按、連刪和滑行。多指同時打字可能漏鍵。取消勾選後重新點試打欄，可比較原流程。未改變 02 的原生程式庫和字典。測試版與正式原版並存，請保留可用鍵盤。

先點注音第 1 鍵，確認單符號候選、連按組字、退格、中英與數字切換、標點及換行。若閃退，重新開啟測試版按「重新整理診斷」，截取底部「最近一次例外」和程序結束代碼。只保留一次 Java 例外及最近的啟動狀態，分別存在應用程式私有的 nine-error3 和 nine-state3。錯誤位置記錄方法名稱及行號，不記錄輸入文字。原生程序意外退出可能沒有 Java 例外。診斷頁的歷史程序結束時間可能屬於先前版本。

模擬測試涵蓋觸控事件順序、取消、邊界、多指、注音及匯出，沒有涵蓋 Android 實際觸控或 Swype 原生組字。APK SHA-256 為 255fd0d84678e57393de0b16b7cb4d7dc7a875b8f1855df5ba0cf5cf6d853e32。

## 02 沿用的 Android 13 修正

測試手機為 XQ-DQ72。使用者確認原版能開啟、測試版 01 無反應。原版 target 21，測試版 01 target 24。核心含兩筆執行區重定位，與目標 API 23 以上的載入規則不相容。本版 target 33，保留原有中文及英文引擎，將兩個 CRT 呼叫移植為位置獨立指令。以 Unicorn 模擬三組基址，核對原版和修改後呼叫參數、堆疊及返回。未在手機上執行，未取得原始錯誤紀錄。沒有變更授權驗證。仍有原廠授權、不同套件簽章及舊平台相容性的風險。

停用通話狀態監控、聯絡人同步與舊網路功能。更新系統元件匯出設定、PendingIntent、輸入法子類型及獨立診斷頁。狀態頁會顯示最近的啟動階段、核心狀態、例外類別和部分方法名稱，不收集鍵入內容。程序結束代碼可能是上版更新前的紀錄，須比對時間。狀態檔存於程式私有資料夾。

## 操作與驗收

啟動桌面的「Swype 九鍵測試」，啟用、選擇測試版，點試打欄。無反應時重新整理診斷，保留狀態截圖。請勿輸入任何敏感內容。

1. 保留現有鍵盤，從系統設定啟用「Swype 九鍵測試」。先在一般文字欄位測試。
2. 確認繁中九鍵、英文、數字及標點。點第 1 鍵可選 ㄅ、ㄉ、ㄚ，再試連續按 7、2 組字。右方切換鍵應開啟 Android 選擇器。檢查手寫與其他語言已退出可用清單。
3. 中、英文分開操作。先在測試版建立少量個人詞，再從鍵盤匯出。中文每列為詞彙、Tab、引擎讀音，英文一行一詞。採用 UTF-8。先以匯出的原格式測試，其他輸入法的讀音格式未驗證。匯入後回到同語言按「寫入」，長按可取消。待寫入內容只保留在目前程序記憶體。檔案上限 4194304 字元。建議分小批測試以免鍵盤停頓。檢查筆數、重新啟動後選字和再匯出結果。無法直接存取另一個套件的資料。
4. 測試版未要求網路、錄音或聯絡人權限。部分舊設定或說明文字可能仍提到已停用功能。沒有實機驗證。

## 重建

在空目錄放置 patch/ 與原始 APK。使用 Linux、Java 21、Apktool 2.11.1、Python 3.9 以上、ECJ 3.38、Android 35 build-tools（解壓目錄 android-15）、Android 33 平台 android.jar 另存為 sdk33.jar、模擬測試用 android-all 5.0.2_r3-robolectric-r0 另存為 android.jar、Python unicorn 套件、zip。準備自己的 test.jks 和僅自己可讀的密碼檔 pass，不要上傳。使用不同簽章不能覆蓋測試版。

```bash
java -jar apktool.jar d com.nuance.swype.oppo_exported.apk -o base
cp -r base src
python3 patch/patch.py
python3 patch/pic.py
python3 patch/modern.py
python3 patch/verify_pic.py
python3 patch/input3.py
python3 patch/contacts4.py
python3 patch/offline5.py
python3 patch/hit6.py
python3 patch/reading7.py
python3 patch/feel8.py
python3 patch/keys9.py
java -jar apktool.jar b src -o raw9.apk
bash patch/build.sh
java -jar apktool.jar d -r -o check09 Swype-Nine-test9.apk
python3 patch/check9.py
cp patch/Test.java.txt Test.java
cp patch/OfflineTest.java.txt OfflineTest.java
cp patch/ReadingTest.java.txt ReadingTest.java
cp patch/FeelTest.java.txt FeelTest.java
cp patch/NineTest.java.txt NineTest.java
java -jar ecj.jar -proc:none -8 -encoding UTF-8 -cp android.jar:out -d tests Test.java OfflineTest.java ReadingTest.java FeelTest.java NineTest.java
java -cp tests:out:android.jar tw.nine.Test
java -cp tests:out:android.jar tw.nine.OfflineTest
java -cp tests:out:android.jar tw.nine.ReadingTest
java -cp tests:out:android.jar tw.nine.FeelTest
java -cp tests:out:android.jar tw.nine.NineTest
```

Test 以模擬物件檢查十組鍵、第二鍵收起及中英匯出。未涵蓋實際畫面、系統選擇器、原生匯入或裝置安裝。
