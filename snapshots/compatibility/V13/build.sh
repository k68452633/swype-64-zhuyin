set -eu
mkdir -p out dex
java -jar ecj.jar -proc:none -8 -encoding UTF-8 -cp sdk33.jar -d out patch/*.java
java -cp android-15/lib/d8.jar com.android.tools.r8.D8 --min-api 26 --lib sdk33.jar --output dex out/tw/nine/*.class
cp dex/classes.dex classes2.dex
cp raw13.apk tmp.apk
zip -q tmp.apk classes2.dex
android-15/zipalign -f 4 tmp.apk aligned.apk
android-15/apksigner sign --ks test.jks --ks-pass file:pass --out Swype-Nine-test13.apk aligned.apk
android-15/apksigner verify --verbose Swype-Nine-test13.apk |head -8
