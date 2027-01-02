# 最初三天的開發歷程（2026-12-11 至 12-13）

這份索引補充既有的[開發歷程](DEVELOPMENT_HISTORY.md)與[復原報告](RECOVERY_REPORT.md)，將早期 28 組已封存的真實原始碼／修改包連結到原始保存時間和當時的修改重點。最初的四個 1.x 原型和後來 V1–V19 相容性補丁是不同系列；V20 起才轉為獨立 Java／DEX 輸入法。

**時間說明：** 下列皆為原始碼 ZIP 或補丁 ZIP 在保存庫留下的建立時間，轉為台灣時間（UTC+8，精確至分鐘），不是推定的 Git commit 時間、正式發布時間或實機驗收時間。功能說明依當時交接文件及歷史 README 整理；不是逐字聊天稿。本次沒有更動舊版檔案或重寫 Git 歷史。V1–V19 為修改包，不是原廠完整原始碼。

## 第一階段：獨立九鍵注音原型（4 版）

| 版本（連至快照） | 原始 ZIP 保存時間 | 原始檔名 | 開發重點 |
|---|---|---|---|
| [1.0.0](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/prototype/1.0.0) | 2026-12-11 18:13 | `ZhuyinNine-source-1.0.0.zip` | 第一個獨立九鍵注音原型。繁體中文離線組字、新酷音詞庫、聲調篩選、英文 QWERTY、數字鍵盤，Shift 雙擊鎖大寫，支援長按選注音或數字。 |
| [1.1.0](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/prototype/1.1.0) | 2026-12-11 18:37 | `ZhuyinNine-source-1.1.0.zip` | 新增個人詞典管理與 TSV 匯入／匯出、讀音簡寫，以及獨立「ㄅㄆ」注音符號鍵盤。 |
| [1.2.0](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/prototype/1.2.0) | 2026-12-11 19:48 | `ZhuyinNine-source-1.2.0.zip` | 改為在原九鍵候選列直接選單獨注音；增加高度調整、語音輸入、系統輸入法切換與展開選字。使用者曾確認這五項正常。 |
| [1.3.0](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/prototype/1.3.0) | 2026-12-11 20:14 | `ZhuyinNine-source-1.3.0.zip` | 依使用者指定重整左右欄、中央三欄、底排與標點配置，保留前版功能。交接時未取得新版排版的實機驗收結果。 |

## 第二階段：Swype 相容性測試（19 版）

| 版本（連至快照） | 原始 ZIP 保存時間 | 原始檔名 | 開發重點 |
|---|---|---|---|
| [V1](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V01) | 2026-12-12 12:28 | `Swype-Nine-patch1.zip` | 轉為使用者提供的舊 Swype APK 修改路線，保留繁中九鍵、英文、數字和標點，移除手寫與其他語言，規劃詞典匯入匯出與切換。出現舊版 Android 警告、鍵盤無法顯示。 |
| [V2](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V02) | 2026-12-12 12:40 | `Swype-Nine-patch2.zip` | 針對 Android 13 啟動相容性修正，更新系統元件與診斷頁；鍵盤終可顯示，但按鍵仍可能閃退。 |
| [V3](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V03) | 2026-12-12 12:50 | `Swype-Nine-patch3.zip` | 新增單點相容觸控模式與錯誤診斷，暫時跳過部分舊手勢，以定位按鍵崩潰。 |
| [V4](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V04) | 2026-12-12 12:54 | `Swype-Nine-patch4.zip` | 停用造成 SecurityException 的聯絡人等背景同步／擷取流程；標點可輸入，其他鍵仍未解決。 |
| [V5](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V05) | 2026-12-12 13:06 | `Swype-Nine-patch5.zip` | 新增離線相容組字，移植新酷音約 16 萬筆讀音詞庫與獨立組字流程；仍遇到原生核心座標判定崩潰。 |
| [V6](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V06) | 2026-12-12 13:13 | `Swype-Nine-patch6.zip` | 改用 Java 畫面按鍵範圍判定，繞過原生核心的觸控崩潰路徑。使用者實機確認開啟離線相容組字後可以打字，舊核心本身未修復。 |
| [V7](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V07) | 2026-12-12 13:31 | `Swype-Nine-patch7.zip` | 組字時左側標點欄改成可滑動讀音與五聲選擇，支援重新選音；選完恢復標點。 |
| [V8](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V08) | 2026-12-12 17:55 | `Swype-Nine-patch8.zip` | 加入按鍵反白、輸入框內注音預覽、恢復熟悉的英文 QWERTY 排列與鍵盤高度。 |
| [V9](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V09) | 2026-12-12 18:06 | `Swype-Nine-patch9.zip` | 重整四排純數字面板；中文右側切換與麥克風分開。使用者後來表示已開始日常使用。 |
| [V10](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V10) | 2026-12-12 19:04 | `Swype-Nine-patch10.zip` | 英文 Shift 雙擊鎖定大寫；完整候選可展開／收合，聲調保留在左欄。 |
| [V11](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V11) | 2026-12-12 21:00 | `Swype-Nine-patch11.zip` | 長按九鍵滑選單獨注音，取消注音角落數字；英文雙頁符號、常用字學習（1,024 筆）及鍵盤左右滑動游標。 |
| [V12](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V12) | 2026-12-12 23:05 | `Swype-Nine-patch12.zip` | 各鍵盤長按退格連刪；語音結果直接顯示在預覽區；EN／注音／123 狀態切換修正。 |
| [V13](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V13) | 2026-12-12 23:49 | `Swype-Nine-patch13.zip` | 修正雙指重疊快速打字漏鍵；依按下先後順序送鍵。事件重播 900 組全通過（非實機延遲量測）。 |
| [V14](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V14) | 2026-12-13 00:13 | `Swype-Nine-patch14.zip` | 逐字選完新詞後顯示「＋」快速加入個人詞典；例如「棒棒的」，不須重新手填整個讀音。 |
| [V15](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V15) | 2026-12-13 00:44 | `Swype-Nine-patch15.zip` | 候選灰底、首選綠字、分隔線、四欄展開選字與右側 ×；英文／符號按鍵放大預覽；清理無用角標、標點左右引號拆開、移除左欄 ¥。 |
| [V16](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V16) | 2026-12-13 08:07 | `Swype-Nine-patch16.zip` | 新增離線下一詞聯想、英文拼字建議與補全；英文移除麥克風並加寬空白鍵。 |
| [V17](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V17) | 2026-12-13 08:25 | `Swype-Nine-patch17.zip` | 縮小左欄讀音與聲調、隱藏捲動條；工具列改為貼上，保留切換；曾加入補充字型。 |
| [V18](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V18) | 2026-12-13 08:40 | `Swype-Nine-patch18.zip` | 英數符常用詞可手動加入詞典、輸入前兩字元提示完整字串；移除 V17 的補充字型與相關罕用字。 |
| [V19](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/compatibility/V19) | 2026-12-13 08:50 | `Swype-Nine-patch19.zip` | 修正電子郵件等長字串和加詞按鈕的顯示、可橫滑查看全文；輸入英數符時隱藏占空間的切換欄，檢查既有選字學習。 |

## 第三階段：獨立 64 位元架構（5 版）

| 版本（連至快照） | 原始 ZIP 保存時間 | 原始檔名 | 開發重點 |
|---|---|---|---|
| [V20](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/standalone/V20) | 2026-12-13 10:11 | `Nine-Zhuyin-20-source.zip` | 將離線九鍵移植至獨立 Android InputMethodService；純 Java／DEX，無 .so，可在 64 位元 ART 執行。當時提供獨立版和舊套件升級版。 |
| [V21](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/standalone/V21) | 2026-12-13 10:39 | `Nine-Zhuyin-21-source.zip` | 工具列改成 A1 貼上、EN、123、B1 設定及 C1 收起；加上 15 秒選字復原、智慧上下文選字、震動設定（輕／中／強）與學習紀錄獨立匯出還原（.n9learn）。 |
| [V22](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/standalone/V22) | 2026-12-13 10:51 | `Swype-64-V22-source.zip` | 正式命名「Swype 64 位元版」，採使用者熟悉的圖示；後續僅維護 64 位元獨立版 tw.nine.modern。 |
| [V23](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/standalone/V23) | 2026-12-13 14:12 | `Swype-64-V23-source.zip` | 大幅改善三字以上連打切分和詞序，例如「很多人」「很多人都知道」。加入 142,134 筆離線字串統計；116 組調參案例首選命中從 60 提升至 112，前三 114（非一般日常準確率）。 |
| [V24](https://github.com/k68452633/swype-64-zhuyin/tree/history/recovered/snapshots/standalone/V24) | 2026-12-13 15:31 | `Swype-64-V24-source.zip` | 只將五個聲調字級上限 16 dp 放大至 19 dp，保持鍵位、標點和其他字級不變；產出完整階段交接報告。 |

## 重要的實機回饋與技術轉折

- **1.2.0：** 使用者確認單獨注音、高度、語音、輸入法切換與展開選字等功能正常；1.3.0 的新排版當時尚未實機確認。
- **V1–V5：** 從鍵盤無法顯示，到鍵盤可顯示但點鍵崩潰，逐步隔離 Android 13 相容性及舊原生引擎問題。V4 處理背景同步例外，V5 加入離線組字，但原生座標判定仍會崩潰。
- **V6：** 使用者確認開啟離線相容組字後可輸入，是第一次突破；未開啟時仍無法輸入。這不是舊原生核心修復的證明。
- **V9：** 使用者開始日常打字；V10、V11 已交付，但原交接文件未確認每一項實機驗收。
- **V13：** 900 組事件重播測試是程式測試，而不是實機延遲量測。
- **V20：** 脫離舊原生函式庫依賴，轉為獨立 Android InputMethodService；V22 確立只維護獨立版的方向。
- **V23：** 長詞連打改善的測試是調整用案例，不應視為日常輸入準確率。

## 原始證據與後續歷史

- [原版原型交接紀錄](https://github.com/k68452633/swype-64-zhuyin/blob/history/recovered/evidence/handoff/ZhuyinNine-Handoff.md)
- [V11 開發交接紀錄](https://github.com/k68452633/swype-64-zhuyin/blob/history/recovered/evidence/handoff/Swype-Nine-Handoff-v11.md)
- [V19 修改包歷史 README](https://github.com/k68452633/swype-64-zhuyin/blob/history/recovered/snapshots/compatibility/V19/README.md)
- [V24 階段交接紀錄](https://github.com/k68452633/swype-64-zhuyin/blob/history/recovered/evidence/handoff/Swype-64-V24-Handoff.md)
- [來源 ZIP 與 Git tree 清冊](https://github.com/k68452633/swype-64-zhuyin/blob/history/recovered/SOURCE_CATALOG.tsv)
- [APK 版本與 SHA-256 清冊](https://github.com/k68452633/swype-64-zhuyin/blob/history/recovered/APK_CATALOG.tsv)
- [V25 起的變更紀錄](../CHANGELOG.md)；[未找到的版本與資料](RECOVERY_REPORT.md)。

索引建立於 2027-01-02；快照及其雜湊沿用既有封存成果。本次重新核對 GitHub 分支與原始 ZIP 保存時間，未重新執行舊版建置或實機驗收。公開倉庫不包含私人保存庫連結、簽署密碼、金鑰、個人詞典或原廠 APK。
