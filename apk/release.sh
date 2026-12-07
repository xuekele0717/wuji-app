#!/usr/bin/env bash
# 一键发版：升版本号 → 打包 → 生成 update 通道文件 → 推送手机
# 用法：
#   bash release.sh "本次更新说明" [新版本名]
# 例：
#   bash release.sh "修复返回键退出问题" 1.1
set -euo pipefail

ADB="C:/Users/23121/Documents/Tools/platform-tools/adb.exe"
WORK="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
NOTE="${1:-未填写更新说明}"
NEWVN="${2:-}"
cd "$WORK"

# 1) versionCode 自增
VC=$(sed -n '1p' version.txt | tr -d ' \r')
VN=$(sed -n '2p' version.txt | tr -d ' \r')
NEWVC=$((VC + 1))
if [ -n "$NEWVN" ]; then VN="$NEWVN"; fi
printf '%s\n%s\n' "$NEWVC" "$VN" > version.txt
echo "版本：versionCode $VC -> $NEWVC ，versionName $VN"
echo "更新说明：$NOTE"

# 2) 把更新说明写入，供 build.sh 生成 version.json
printf '%s' "$NOTE" > release-notes.txt

# 3) 打包
bash build.sh 2>&1 | tail -3

# 4) 成品放到项目根目录，并在根目录留一个版本无关的 物记.apk 供更新通道下载
OUTNAME="wuji-${VN}-b${NEWVC}.apk"
cp 物记.apk "../${OUTNAME}"
cp 物记.apk ../wuji-latest.apk
echo "成品：../${OUTNAME}"

# 5) 用真实 apk 文件名重写 version.json（build.sh 生成的那份因 apk 名固定先覆盖掉）
"$(dirname "$0")/../apk/rewrite_json.py" "$NEWVC" "$VN" "$OUTNAME" "$NOTE" 2>/dev/null || \
python - "$NEWVC" "$VN" "$OUTNAME" "$NOTE" <<'PYEOF_JSON'
import sys, io, json
vcode, vname, apk, notes = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]
data = {'versionCode': int(vcode), 'versionName': vname, 'apk': apk, 'notes': notes}
io.open('../version.json', 'w', encoding='utf-8').write(json.dumps(data, ensure_ascii=False, indent=2))
PYEOF_JSON
cat ../version.json

# 6) 推送到已连接的手机并调起安装器（可选）
"$ADB" start-server >/dev/null 2>&1 </dev/null || true
DEV=$("$ADB" devices </dev/null 2>/dev/null | grep -c "device$" || true)
if [ "${DEV:-0}" -lt 1 ]; then
  echo ""
  echo "未检测到安卓设备。APK 与 version.json 已就绪。"
  echo "其他手机升级方式：启动网页版服务后，在 App「设置 → 检查更新」填入电脑地址。"
  exit 0
fi

REMOTE="/sdcard/Download/wuji-b${NEWVC}.apk"
"$ADB" push 物记.apk "$REMOTE" </dev/null 2>&1 | tail -1
"$ADB" shell am start -a android.intent.action.VIEW \
  -d "file://${REMOTE}" -t application/vnd.android.package-archive </dev/null >/dev/null 2>&1 || true

echo ""
echo "已在手机上弹出安装窗口。其他手机可走「设置 → 检查更新」。"
