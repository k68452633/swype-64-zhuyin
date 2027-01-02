# Swype 九鍵測試 1

原始檔 com.nuance.swype.oppo_exported.apk 的 SHA-256 為 9d91d31b317386c4436d67d41f68e5f5328868342b422b347a27669b3f3ce268。這份補丁不含原版程式、簽署金鑰或個人詞典。應用程式 ID 為 com.nuance.swype.oppo.nine。保留原生 armeabi 引擎，沒有加入 64 位元支援。原始授權、裝置和簽章相容性尚未實測。

## 操作與驗收

1. 保留現有鍵盤，從系統設定啟用「Swype 九鍵測試」。先在一般文字欄位測試。
2. 確認繁中九鍵、英文、數字及標點。點第 1 鍵可選 ㄅ、ㄉ、ㄚ，再試連續按 7、2 組字。右方切換鍵應開啟 Android 選擇器。檢查手寫與其他語言已退出可用清單。
3. 中、英文分開操作。先在測試版建立少量個人詞，再從鍵盤匯出。中文每列為詞彙、Tab、引擎讀音，英文一行一詞。採用 UTF-8。先以匯出的原格式測試，其他輸入法的讀音格式未驗證。匯入後回到同語言按「寫入」，長按可取消。待寫入內容只保留在目前程序記憶體。檔案上限 4194304 字元。建議分小批測試以免鍵盤停頓。檢查筆數、重新啟動後選字和再匯出結果。無法直接存取另一個套件的資料。
4. 測試版未要求網路、錄音或聯絡人權限。部分舊設定或說明文字可能仍提到已停用功能。沒有實機驗證。

## 重建

在空目錄放置 patch/ 與原始 APK。使用 Linux、Java 21、Apktool 2.11.1、Python 3、ECJ 3.38、Android 35 build-tools（解壓目錄 android-15）、供編譯的 android.jar（本次使用 android-all 5.0.2_r3-robolectric-r0）、zip。準備自己的 test.jks 和僅自己可讀的密碼檔 pass，不要上傳。使用不同簽章不能覆蓋測試版。

```bash
java -jar apktool.jar d com.nuance.swype.oppo_exported.apk -o base
cp -r base src
python3 patch/patch.py
java -jar apktool.jar b src -o raw.apk
bash patch/build.sh
cp patch/Test.java.txt Test.java
java -jar ecj.jar -proc:none -8 -encoding UTF-8 -cp android.jar:out -d tests Test.java
java -cp tests:out:android.jar tw.nine.Test
```

Test 以模擬物件檢查十組鍵、第二鍵收起及中英匯出。未涵蓋實際畫面、系統選擇器、原生匯入或裝置安裝。
