set -eu
cp patch/RankingTest.java.txt RankingTest.java
cp patch/StripTest.java.txt StripTest.java
java -jar ecj.jar -proc:none -8 -encoding UTF-8 -cp android.jar:out -d tests RankingTest.java StripTest.java
java -cp tests:out:android.jar tw.nine.RankingTest
java -Djava.awt.headless=true -cp tests:out:android.jar tw.nine.StripTest "$@"
