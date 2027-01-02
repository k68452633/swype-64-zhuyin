# 16 版離線詞庫

一般重建直接使用 app/src/main/assets。另行更新語料時，在專案根目錄建立 data16，依下列檔名放入各項輸入，在 Python 3 環境安裝 opencc-python-reimplemented 0.1.7，執行 python3 data/model16/generate.py。程式使用 s2twp 轉換，另讀取 data/assets/lexicon.tsv 和 data/model16/daily.txt。資料來源會更新，如有變動，應重新核對筆數、授權、建議順序及測試。模型資料包不含原始例句。

中文的 Tatoeba 例句依 CC BY 2.0 FR 使用。作者與句子編號見 assets/Tatoeba-credits.txt。新酷音來源和授權見 assets/DICTIONARY-NOTICE.txt。英文詞頻取自 Wolf Garbe 的 SymSpell，轉為相對名次，加入常用品牌詞並篩除部分拼字。SymSpell、Google Books Ngram 與 SCOWL 來源及聲明見 assets/prediction-notices.txt。

- [full.bz2](https://downloads.tatoeba.org/exports/per_language/cmn/cmn_sentences_detailed.tsv.bz2) 的 SHA-256 為 aa78ac9fe4686e3a2b366251d5d1d4a84caa0b05b3a8a96aa4d833893b6171ed。
- [frequency_dictionary_en_82_765.txt](https://raw.githubusercontent.com/wolfgarbe/SymSpell/master/SymSpell/frequency_dictionary_en_82_765.txt) 的 SHA-256 為 c604e1121e398ae7c7fbf777f11e0a0f2fa66eda932cb9fba1321466cf3acd7b。
- [LICENSE](https://raw.githubusercontent.com/wolfgarbe/SymSpell/master/LICENSE) 的 SHA-256 為 858e5c7e7a38824f33cf466719509884f2ee5e35992dbfce377fec0656545814。
- [scowl1.html](https://wordlist.aspell.net/scowl_v1-readme) 的 SHA-256 為 9c1c0f5f535575176cea2c6cef6438850b1732b97a43c994f69a35a4cb8506e7。
