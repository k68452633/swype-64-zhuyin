#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
out=build/standalone/classes
target=build/jvm
api=${API:-../android.jar}
ecj=${ECJ:-../ecj.jar}
compile(){ java -jar "$ecj" -proc:none -8 -encoding UTF-8 -cp "$target:$out:$api" -d "$@"; }
mkdir -p "$target"
compile "$target" tests/*Test.java
for f in tests/*Test.java; do java -Djava.awt.headless=true -cp "$target:$out:$api" "tw.nine.$(basename "$f" .java)"; done
compile build/replay tests/replay/*.java
java -cp "build/replay:$target:$out:$api" tw.nine.Replay current
compile build/control tests/replay16/*.java
java -cp "build/control:$target:$out:$api" tw.nine.CheckSuggestions
compile build/paste tests/replay16/InputMethodService.java tests/replay16/EditorInfo.java tests/replay17/*.java
java -cp "build/paste:$target:$out:$api" tw.nine.CheckPaste
compile build/terms tests/replay16/InputMethodService.java tests/replay16/EditorInfo.java tests/replay17/Toast.java tests/replay18/*.java
java -cp "build/terms:$target:$out:$api" tw.nine.CheckTerms
