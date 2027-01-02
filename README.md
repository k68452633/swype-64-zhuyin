# Swype 九鍵注音｜歷史原始碼封存

建立於 2027-01-02。這是 **history/recovered** 獨立封存分支；最新穩定版仍在 [main](https://github.com/k68452633/swype-64-zhuyin/tree/main)（V33.4）。不要將此分支合併回 main。

## 逐版原始碼快照

| 系列 | 內容 | 性質 |
|---|---|---|
| [Prototype 1.0.0–1.3.0](snapshots/prototype) | 四個版本，各自完整目錄 | 獨立九鍵注音原型 |
| [Compatibility V01–V19](snapshots/compatibility) | 十九個版本，各自完整補丁目錄 | 當時的修改包，不是舊版 Swype 完整原始碼 |
| [Standalone V20–V24、V30.4、V30.5](snapshots/standalone) | 七個版本 | V20–24 為實際原始碼 ZIP；V30.4/30.5 為當時建置用 app + build.sh 快照，缺少完整歷史測試目錄 |

上述 30 組快照共 2,433 個檔案（含跨版重複路徑），原檔位元組與 Git blob 校驗一致。37 張歷史測試畫面未公開，但仍在原始 ZIP 可取回；所有程式、詞庫與可辨識授權的既有資源均已收錄。各版資料維持當時狀態，未改寫為最新版，未重新編譯或假造 Git 歷史。

- [SOURCE_CATALOG.tsv](SOURCE_CATALOG.tsv)：來源 ZIP SHA-256、快照 Git tree SHA、檔案數及性質。
- [EXCLUDED_FILES.tsv](EXCLUDED_FILES.tsv)：未公開的測試圖片及其 SHA-256。
- [APK_CATALOG.tsv](APK_CATALOG.tsv)：59 個已確認 APK 的 SHA-256、套件、版本代碼、大小。APK 本體保留私人空間，不含在公開倉庫。
- [歷史交接文件](evidence/handoff)：已刪除私人檔案連結，其餘內容為歷史記錄。
- [歷史測試紀錄](evidence/tests)：早期 V30.0–V30.6 等仍保存的實際測試及建置輸出，去除本機工作路徑。
- [復原與缺失報告](https://github.com/k68452633/swype-64-zhuyin/blob/main/docs/RECOVERY_REPORT.md)：逐一列出無法找回的部分及來源界線。

早期相容性補丁依賴使用者原有的舊版 APK 和簽署環境。沒有上傳原廠 APK、原生引擎、簽署金鑰、密碼、個人詞典、學習或剪貼簿備份。舊版圖樣及第三方資料的權利歸其權利人；授權通知沿用原專案檔案。
