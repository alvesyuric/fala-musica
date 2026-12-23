#!/bin/sh
# Gera o APK no Linux (pacotes: aapt dalvik-exchange zipalign apksigner android-sdk-platform-23 e um JDK)
set -e
cd "$(dirname "$0")"
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf build && mkdir -p build/classes
javac -nowarn -source 8 -target 8 -cp $JAR -d build/classes $(find src -name '*.java')
dalvik-exchange --dex --min-sdk-version=23 --output=build/classes.dex build/classes
aapt package -f -M AndroidManifest.xml -S res -I $JAR -F build/base.apk
(cd build && aapt add base.apk classes.dex >/dev/null)
zipalign -f 4 build/base.apk build/alinhado.apk
[ -f chave.jks ] || keytool -genkeypair -keystore chave.jks -storepass falamusica -keypass falamusica \
  -alias app -keyalg RSA -keysize 2048 -validity 10000 -dname CN=FalaMusica
apksigner sign --ks chave.jks --ks-pass pass:falamusica --out build/FalaMusica.apk build/alinhado.apk
