set -eu
java -jar ecj.jar -proc:none -8 -encoding UTF-8 -cp tests:out:android.jar -d paste-classes patch/replay16/InputMethodService.java patch/replay16/EditorInfo.java patch/replay17/*.java
java -cp paste-classes:tests:out:android.jar tw.nine.CheckPaste
