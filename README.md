# Swype 64 位元版｜九鍵注音 V33.5

這是一套以個人使用習慣為主的 Android 九鍵注音輸入法。從舊版相容性測試逐步發展為獨立的 Java Android IME，保留熟悉的九鍵輸入方式，並加入本機詞庫、個人化排序與快捷操作。

**最新版本：V33.5（2027-01-02）**。調整數字九鍵符號排列；V33.4 已由使用者確認穩定，V33.5 待真機回報。

| 項目 | 內容 |
|---|---|
| 套件 | `tw.nine.modern` |
| 版本碼 | 1081662 |
| Android | 最低 API 26，目標 API 35 |
| 執行方式 | Java / DEX；不依賴原版 32 位元原生引擎或 .so |
| 權限 | VIBRATE；語音由系統辨識服務處理 |

## 主要功能

- 九鍵注音、聲調篩選、長詞選字、候選展開、智慧聲調容錯（精確候選優先）。
- 個人詞典搜尋、讀音優先／忘記排序、20,000 筆學習統計與學習容量顯示；自動連續詞組累積兩次可加入候選。
- 英文 QWERTY、拼字輔助、數字九鍵與符號頁；數字長按常用詞與自訂顯示縮寫；常用符號為逗號、負號、百分比、小數點。
- 長按注音 ABC、英文逗號、數字笑臉、符號笑臉，開啟同一 5×3 Emoji 滑選面板。可在設定編輯與拖曳排序；組合 Emoji 可一次退格刪除。
- 標點欄與設定支援直接長按拖曳排序；中文後快速雙擊空格輸入句號。
- 全選／手動反白後繁轉簡、複製、剪貼簿歷史搜尋與釘選、語音直接輸入。
- 未選字時紅色 Enter 長按清除整串；固定禁用滑動游標，避免誤輸出。切換 App／欄位的組字清除受 Android 編輯器連線時序限制，並未保證適用所有 App。
- 可自訂鍵盤高度、各區字級、震動、配色、下一詞預測（預設關）與移動游標時的組字處理。

## 安裝與資料

同一套件的更新需要沿用原簽章，不要先解除安裝。如果自行以另一把金鑰編譯，無法直接覆蓋安裝原版簽署的 APK。

設定內提供個人詞典 TSV、學習紀錄 .n9learn 以及完整 .n9backup 匯出／還原功能。完整備份 v6 支援舊格式，包含個人詞典、學習、設定、剪貼簿、常用詞和 Emoji 等內容；備份未加密，請私人保存。此公開儲存庫不含使用者的備份、簽署金鑰、密碼或 APK。

## 建置

需要 Linux、Bash、JDK 21、Android SDK platform 35、build-tools 35.0.0、ECJ 3.38.0、Python 3、zip。原簽署金鑰不在此儲存庫。

```bash
export TOOLS="$ANDROID_HOME/build-tools/35.0.0"
export SDK="$ANDROID_HOME/platforms/android-35/android.jar"
export ECJ="$HOME/tools/ecj-3.38.0.jar"
export KS="$HOME/keys/nine.jks"
export PASSFILE="$HOME/keys/nine.pass"
bash build.sh standalone
python3 tests/verify.py
```

輸出 `Swype-64-V33.5.apk`。若有 V33.4 APK，可執行 `python3 tests/verify.py /path/to/Swype-64-V33.4.apk` 核對升級簽章與資源。

Windows 可參考 `build-win.ps1`。測試方式：

```bash
bash tests/android/run.sh standalone
export API="$PWD/build/robo-standalone/android-all-13-robolectric-9030017.jar"
bash tests/run.sh
```

Robolectric 測試用 Android 13／15 模擬系統與 APK 資源，不等同真機驗證。完整的測試與版本紀錄見下方。

## 開發與來源

- [版本變更紀錄](CHANGELOG.md)：逐版功能變更與歷史設定。
- [開發歷程](docs/DEVELOPMENT_HISTORY.md)：初期限制、64 位元重建、設計取捨與穩定版。
- [開發歷史復原與缺失報告](docs/RECOVERY_REPORT.md)：30 組歷史快照、59 個 APK 清冊與尚未找回的版本。
- [逐版歷史原始碼封存](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered)：獨立分支，不影響最新版。
- [測試紀錄](reports/README.md)：分版本測試結果與 V33.5 APK 檢核。
- [後續規劃](ROADMAP.md)：目前維護狀態。

內建離線詞庫來源及授權見 `app/src/main/assets/DICTIONARY-NOTICE.txt`、`COPYING-LGPL-2.1.txt`、`Tatoeba-credits.txt`、`prediction-notices.txt` 及 `data/model16/SOURCES.md`。舊版圖樣沿用原專案資源，不聲稱擁有第三方資源授權；本次不新增舊版 APK、原生程式或第三方圖樣。Swype 名稱與相關商標權利歸其權利人。
