#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""由 release.sh 调用：用真实的 apk 文件名重写 version.json"""
import io
import json
import sys

vcode, vname, apk, notes = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]
data = {'versionCode': int(vcode), 'versionName': vname, 'apk': apk, 'notes': notes}
with io.open('../version.json', 'w', encoding='utf-8') as f:
    f.write(json.dumps(data, ensure_ascii=False, indent=2))
print('version.json：', data)
