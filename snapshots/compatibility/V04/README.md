# Swype 九鍵測試 04

原始檔 com.nuance.swype.oppo_exported.apk 的 SHA-256 為 9d91d31b317386c4436d67d41f68e5f5328868342b422b347a27669b3f3ce268。這份補丁不含原版程式、簽署金鑰或個人詞典。應用程式 ID 為 com.nuance.swype.oppo.nine。保留原生 armeabi 引擎，沒有加入 64 位元支援。原始授權、裝置和簽章相容性尚未實測。

## 04 聯絡人同步例外修正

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

在空目錄放置 patch/ 與原始 APK。使用 Linux、Java 21、Apktool 2.11.1、Python 3、ECJ 3.38、Android 35 build-tools（解壓目錄 android-15）、Android 33 平台 android.jar 另存為 sdk33.jar、模擬測試用 android-all 5.0.2_r3-robolectric-r0 另存為 android.jar、Python unicorn 套件、zip。準備自己的 test.jks 和僅自己可讀的密碼檔 pass，不要上傳。使用不同簽章不能覆蓋測試版。

```bash
java -jar apktool.jar d com.nuance.swype.oppo_exported.apk -o base
cp -r base src
python3 patch/patch.py
python3 patch/pic.py
python3 patch/modern.py
python3 patch/verify_pic.py
python3 patch/input3.py
python3 patch/contacts4.py
java -jar apktool.jar b src -o raw4.apk
bash patch/build.sh
java -jar apktool.jar d -r -o check04 Swype-Nine-test4.apk
python3 patch/check4.py
cp patch/Test.java.txt Test.java
java -jar ecj.jar -proc:none -8 -encoding UTF-8 -cp android.jar:out -d tests Test.java
java -cp tests:out:android.jar tw.nine.Test
```

Test 以模擬物件檢查十組鍵、第二鍵收起及中英匯出。未涵蓋實際畫面、系統選擇器、原生匯入或裝置安裝。
