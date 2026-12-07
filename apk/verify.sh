#!/bin/bash
# 一次性：重启 adb、建立转发、用 CDP 在设备里执行表达式
# 用法：bash verify.sh "<js expression>"
ADB="C:/Users/23121/Documents/Tools/platform-tools/adb.exe"
NODE="C:/Users/23121/.dsh/dsh-runtimes/dsh-primary-runtime/dependencies/node/bin/node.exe"
EXPR="${1:-1+1}"

"$ADB" start-server >/dev/null 2>&1 </dev/null
PID=$("$ADB" shell pidof com.wuji.app </dev/null 2>/dev/null | tr -d '\r')
if [ -z "$PID" ]; then
  echo "APP_NOT_RUNNING"
  exit 3
fi
"$ADB" forward --remove-all >/dev/null 2>&1 </dev/null
"$ADB" forward tcp:9333 localabstract:webview_devtools_remote_$PID >/dev/null 2>&1 </dev/null

cd "$(dirname "$0")" || exit 4
"$NODE" cdp.js "$EXPR" 2>&1 </dev/null
