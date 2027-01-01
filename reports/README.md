# 測試紀錄

歷史測試輸出為各次版本開發時保存的記錄，不表示在 V33.4 重新執行了所有歷史測試；保留原有訊息，移除本機工作目錄路徑。不新增使用者實機截圖或個人資料。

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

最新穩定版完成 Android 13／15 Robolectric 操作測試，各 60 次 Emoji 選取，共 120 次；另外兩個標點拖曳回歸測試通過。英文鍵位與拼字單元測試亦通過。APK 的 SHA-256 為 `400c52ceafbf0aa315c2dc21c491782949a8c8ad494382cad16ecc35a1eeadfb`；簽章與 V33.3 相同。模擬測試可能出現 Invalid ID 0x00000000 訊息，測試未因此中斷；非實機安裝驗證。

使用者在真機回報 V33.4 功能正常。未宣稱所有 Android 應用程式輸入框或所有裝置均已驗證。
