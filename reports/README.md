# 測試紀錄

歷史測試輸出為各次版本開發時保存的記錄，不表示每個版本都重新執行了所有歷史測試；保留原有訊息，移除本機工作目錄路徑。不新增使用者實機截圖或個人資料。

| 驗證 | 報告 |
|---|---|
| V30.7–V32.4 | `android*.log`、`jvm*.log`、`verify*.log`（依版本號） |
| V32.2 聲調容錯獨立測試 | `tone-qa322-round1.log` 至 `tone-qa322-round3.log` |
| V32.5／V32.6 Emoji 選取 | `emoji325.log`、`emoji326.log` |
| V32.7 注音按鍵間距 | `gap327.log` |
| V33.0 直接語音、數字切換 | `test330.log` |
| V33.1–V33.3 標點拖曳、空格句號、數字鍵與排序 | `test331.log`、`test332.log`、`test333.log` |
| V33.4 Emoji 四入口、排序、備份 | `test334.log` |
| V33.4 標點等回歸 | `regression334.log` |
| V33.4 英文鍵位與拼字 | `jvm334.log` |
| V33.4 APK 簽章、套件、版本、ZIP 對齊 | `verify334.log` |
| V33.5 JVM 完整回歸、數字鍵位 | `jvm335.log` |
| V33.5 Android 13／15 數字鍵位、長按詞彙、備份槽相容（獨立測試） | `focus335.log` |
| V33.5 Android 舊測試回歸 | `android335.log` |
| V33.5 APK 簽章及完整性 | `verify335.log`、`compile335.log` |

最新穩定版完成 Android 13／15 Robolectric 操作測試，各 60 次 Emoji 選取，共 120 次；另外兩個標點拖曳回歸測試通過。英文鍵位與拼字單元測試亦通過。APK 的 SHA-256 為 `400c52ceafbf0aa315c2dc21c491782949a8c8ad494382cad16ecc35a1eeadfb`；簽章與 V33.3 相同。模擬測試可能出現 Invalid ID 0x00000000 訊息，測試未因此中斷；非實機安裝驗證。

使用者在真機回報 V33.4 功能正常。未宣稱所有 Android 應用程式輸入框或所有裝置均已驗證。

## V33.5（2027-01-02）

JVM 完整測試成功；Android 13、15 的 V335Test 兩項均通過，包含 `-12.5%,` 短按、14 個常用詞及縮寫、舊 *／# 儲存槽還原、實際長按、設定刷新及符號頁。原有 14 項 Android 回歸中 12 項通過（含兩個版本的 Emoji、聲調、間距、語音、標點等）；兩項 AndroidBoardTest 在舊的 ABC 無障礙描述斷言失敗：V33.4 已將描述改為「切換英文，長按 Emoji 選擇」。更新測試預期，不修改產品的 ABC 行為；該完整舊測試修改後尚未再次執行。實機仍待使用者確認。

APK SHA-256：`c78eb7aad287b1f6b0a0c23cbb9c107063cbe760aa4daf96de5c8bcd014e3ac8`；套件 tw.nine.modern，版本碼 1081662，簽章與 V33.4 一致。
