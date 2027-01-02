set -eu
java -jar ecj.jar -proc:none -8 -encoding UTF-8 -cp tests:out:android.jar -d controller-classes patch/replay16/*.java
java -cp controller-classes:tests:out:android.jar tw.nine.CheckSuggestions
