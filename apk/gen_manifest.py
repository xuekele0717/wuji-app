# -*- coding: utf-8 -*-
"""把 version.txt 的版本号注入 AndroidManifest，生成 AndroidManifest.gen.xml。
原因：AndroidManifest.xml 里写死的 android:versionCode 会覆盖 aapt2 的 --version-code，
      导致每版打出来的包都是同一个版本号，覆盖安装失败。"""
import io
import re
import sys

vcode = sys.argv[1].strip()
vname = sys.argv[2].strip()

s = io.open('AndroidManifest.xml', encoding='utf-8').read()
s = re.sub(r'android:versionCode="[^"]*"', 'android:versionCode="%s"' % vcode, s, count=1)
s = re.sub(r'android:versionName="[^"]*"', 'android:versionName="%s"' % vname, s, count=1)
io.open('AndroidManifest.gen.xml', 'w', encoding='utf-8').write(s)
print('manifest version injected: %s %s' % (vcode, vname))
