set -eu
java -jar ecj.jar -proc:none -8 -encoding UTF-8 -cp tests:out:android.jar -d terms-classes patch/replay16/InputMethodService.java patch/replay16/EditorInfo.java patch/replay17/Toast.java patch/replay18/*.java
java -cp terms-classes:tests:out:android.jar tw.nine.CheckTerms "$@"
