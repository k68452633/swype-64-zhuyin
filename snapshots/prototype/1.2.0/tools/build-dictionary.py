#!/usr/bin/env python3
"""Convert the bundled Chewing CSV files to the keyboard's UTF-8 lexicon."""
import csv
import math
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
TONES = "ˉˊˇˋ˙"
PHONETIC = set("ㄅㄆㄇㄈㄉㄊㄋㄌㄍㄎㄏㄐㄑㄒㄓㄔㄕㄖㄗㄘㄙㄚㄛㄜㄝㄞㄟㄠㄡㄢㄣㄤㄥㄦㄧㄨㄩ")
COMMON = "的一是我有在不人好你了這中為他時來用也要得就可下去到對能會說和可以家台灣個們沒哦很想日知因現在還開大看心嗎吧呢謝怎麼都於多再請打字早安午晚愛吃玩上電手學今天工作明天朋友"


def normalize(syllable):
    tone = next((tone for tone in TONES if tone in syllable), "ˉ")
    letters = "".join(letter for letter in syllable if letter not in TONES)
    if not 1 <= len(letters) <= 3 or not set(letters) <= PHONETIC:
        return None
    return letters + str(TONES.index(tone) + 1)


def main():
    entries = {}
    for filename in ("word.csv", "tsi.csv"):
        with (ROOT / "dictionary/upstream" / filename).open(encoding="utf-8-sig") as source:
            for row in csv.reader(source):
                if len(row) < 3 or row[0].startswith("#") or not row[1].isdigit():
                    continue
                word = row[0]
                if not word or any(ord(ch) < 0x3400 for ch in word):
                    continue
                syllables = [normalize(part) for part in " ".join(row[2:]).split()]
                if len(syllables) != len(word) or len(syllables) > 10 or not all(syllables):
                    continue
                score = round(100 * math.log1p(int(row[1])))
                if len(word) == 1 and word in COMMON:
                    score = max(score, 1150 - COMMON.index(word) * 2)
                key = (word, " ".join(syllables))
                entries[key] = max(entries.get(key, 0), score)
    out = ROOT / "app/src/main/assets/lexicon.tsv"
    with out.open("w", encoding="utf-8", newline="\n") as dest:
        for (word, sounds), score in entries.items():
            dest.write(f"{word}\t{score}\t{sounds}\n")
    print(f"{len(entries):,} pronunciations written to {out.name}")


if __name__ == "__main__":
    main()
