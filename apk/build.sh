#!/usr/bin/env bash
set -euo pipefail

SDK="C:/Users/23121/Documents/Tools/android-sdk"
BT="$SDK/build-tools-x/android-13"
PLATFORM="$SDK/platform-33-x/android-13"
JAVA_HOME="C:/Users/23121/Documents/Tools/jdk-17.0.2"
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

# 版本号从 version.txt 读取：第一行 versionCode（整数，每次发版必须 +1），第二行 versionName
VCODE=$(sed -n '1p' version.txt | tr -d ' \r')
VNAME=$(sed -n '2p' version.txt | tr -d ' \r')
if [ -z "$VCODE" ] || [ -z "$VNAME" ]; then
  echo "ERROR: version.txt 需两行：第一行 versionCode，第二行 versionName"
  exit 1
fi
echo "打包版本：versionCode=$VCODE versionName=$VNAME"

PY="C:/Users/23121/.dsh/dsh-runtimes/dsh-primary-runtime/dependencies/python/python.exe"
WORK="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$WORK"
rm -rf assets gen classes dex res.zip app-unsigned.apk app-aligned.apk AndroidManifest.gen.xml
mkdir -p assets gen classes dex res/mipmap-xxhdpi

# 把 index.html 里的版本占位符替换成真实版本号，再放进 assets
"$PY" - "$VCODE" "$VNAME" <<'PYEOF_INNER'
import sys, io
vcode, vname = sys.argv[1], sys.argv[2]
import re
src = io.open('../index.html', encoding='utf-8').read()
src = re.sub(r"const APP_VER='[^']*';", "const APP_VER='%s';" % vname, src, count=1)
src = re.sub(r"const APP_VCODE=\d+;", "const APP_VCODE=%s;" % vcode, src, count=1)
src = src.replace('__APP_VERSION__', vname).replace('__APP_VCODE__', vcode)
io.open('assets/index.html', 'w', encoding='utf-8').write(src)
print('index.html 版本注入：', vname, vcode)
PYEOF_INNER
rm -rf assets/covers
mkdir -p assets/covers
cp covers/*.jpg assets/covers/

# 图标
"$PY" gen_icon.py

"$BT/aapt2.exe" compile --dir res -o res.zip
"$PY" gen_manifest.py "$VCODE" "$VNAME"

"$BT/aapt2.exe" link \
  -o app-unsigned.apk \
  -I "$PLATFORM/android.jar" \
  --manifest AndroidManifest.gen.xml \
  -A assets \
  --java gen \
  --min-sdk-version 24 --target-sdk-version 33 \
  --version-code "$VCODE" --version-name "$VNAME" \
  res.zip

"$JAVA_HOME/bin/javac.exe" -encoding UTF-8 -source 8 -target 8 \
  -bootclasspath "$PLATFORM/android.jar" \
  -d classes gen/com/wuji/app/R.java src/com/wuji/app/MainActivity.java -nowarn

"$JAVA_HOME/bin/java.exe" -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 \
  --lib "$PLATFORM/android.jar" --min-api 24 --output dex \
  $(find classes -name '*.class')

"$PY" add_dex.py

"$BT/zipalign.exe" -f -p 4 app-unsigned.apk app-aligned.apk

if [ ! -f debug.keystore ]; then
  "$JAVA_HOME/bin/keytool.exe" -genkeypair -v -keystore debug.keystore \
    -storepass android -keypass android -alias androiddebugkey \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
fi

rm -f 物记.apk
"$BT/apksigner.bat" sign --ks debug.keystore --ks-pass pass:android \
  --key-pass pass:android --ks-key-alias androiddebugkey \
  --out 物记.apk app-aligned.apk

"$BT/apksigner.bat" verify --print-certs 物记.apk | head -5

# 生成 version.json（供 App 内「检查更新」读取）
"$PY" - "$VCODE" "$VNAME" <<'PYEOF_JSON'
import sys, io, json
vcode, vname = sys.argv[1], sys.argv[2]
notes = ''
try:
    notes = io.open('release-notes.txt', encoding='utf-8').read().strip()
except Exception:
    pass
data = {'versionCode': int(vcode), 'versionName': vname,
        'apk': 'wuji-latest.apk', 'notes': notes}
io.open('../version.json', 'w', encoding='utf-8').write(json.dumps(data, ensure_ascii=False, indent=2))
print('version.json：', data)
PYEOF_JSON
ls -lh 物记.apk
echo BUILD_OK
