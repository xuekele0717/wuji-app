#!/usr/bin/env bash
# 一键发版：升版本 → 编译正式包 → 建 GitHub Release
# 用法：bash 发版.sh "更新说明"
set -euo pipefail

export JAVA_HOME="C:/Users/23121/Documents/Tools/jdk-17.0.2"
export ANDROID_HOME="C:/Users/23121/Documents/Tools/android-sdk"
export PATH="$PATH:/c/Users/23121/Documents/Tools/gh/bin:/c/Users/23121/Documents/Tools/gradle/gradle-8.13/bin"

NOTE="${1:-优化与修复}"
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT"

# 1) 版本号自增
VC=$(sed -n '1p' compose/version.txt | tr -d ' \r')
VN=$(sed -n '2p' compose/version.txt | tr -d ' \r')
NEWVC=$((VC + 1))
NEWVN="${2:-$VN}"
printf '%s\n%s\n' "$NEWVC" "$NEWVN" > compose/version.txt
echo "版本：b$VC -> b$NEWVC ，v$VN -> v$NEWVN"
echo "说明：$NOTE"

# 2) 编译
cd compose
timeout 600 gradle.bat :app:assembleRelease --console=plain -q
APK="app/build/outputs/apk/release/app-release.apk"
[ -f "$APK" ] || { echo "编译产物不存在，发版中止"; exit 1; }
cd "$ROOT"

# 3) 改名并复制到根目录
OUT="wuji-${NEWVN}-b${NEWVC}.apk"
cp "compose/$APK" "$OUT"
cp "compose/$APK" wuji-latest.apk
SIZE=$(stat -c%s "$OUT" 2>/dev/null || stat -f%z "$OUT")
echo "成品：$OUT（$((SIZE / 1048576)) MB）"

# 4) 建 GitHub Release 并上传 APK
TAG="v${NEWVN}"
gh release create "$TAG" "$OUT" \
  --repo xuekele0717/wuji-app \
  --title "物记 v${NEWVN}" \
  --notes "$NOTE
versionCode: ${NEWVC}" || {
    echo "Release 已存在，改为上传到该 tag"
    gh release upload "$TAG" "$OUT" --repo xuekele0717/wuji-app --clobber
}

echo ""
echo "已发布：https://github.com/xuekele0717/wuji-app/releases/tag/${TAG}"
echo "手机端：App → 设置 → 检查更新 → 下载并安装"

# 5) 提交版本号变更
git add compose/version.txt && git commit -m "chore: bump to v${NEWVN} (b${NEWVC})" -q || true
git push -q origin main 2>/dev/null || git push -q origin master 2>/dev/null || true
