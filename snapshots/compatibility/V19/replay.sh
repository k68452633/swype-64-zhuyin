set -eu
classes=${1:-out}
java -jar ecj.jar -proc:none -8 -encoding UTF-8 -cp "$classes:android.jar" -d replay-classes patch/replay/*.java
java -cp "replay-classes:$classes:android.jar" tw.nine.Replay "${2:-current}"
