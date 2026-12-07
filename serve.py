#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""物记 网页版：局域网静态服务器（供 iPhone Safari 访问）"""
import http.server
import socket
import socketserver
import os
import sys

PORT = int(os.environ.get("PORT", "8080"))
os.chdir(os.path.dirname(os.path.abspath(__file__)))


def lan_ip():
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.connect(("8.8.8.8", 80))
        ip = s.getsockname()[0]
        s.close()
        return ip
    except Exception:
        return "127.0.0.1"


class Handler(http.server.SimpleHTTPRequestHandler):
    # 让 .apk / .json 有正确的 MIME，安卓才能识别为安装包
    extensions_map = dict(http.server.SimpleHTTPRequestHandler.extensions_map)
    extensions_map.update({
        ".apk": "application/vnd.android.package-archive",
        ".json": "application/json; charset=utf-8",
        ".html": "text/html; charset=utf-8",
        ".jpg": "image/jpeg",
        ".png": "image/png",
    })

    def end_headers(self):
        # 允许 App / 网页从任意来源读取版本信息与下载更新包
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "GET, HEAD, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "*")
        self.send_header("Cache-Control", "no-store")
        super().end_headers()

    def do_OPTIONS(self):
        self.send_response(204)
        self.end_headers()

    def log_message(self, fmt, *args):
        sys.stdout.write("%s - %s\n" % (self.address_string(), fmt % args))


class Server(socketserver.ThreadingTCPServer):
    allow_reuse_address = True


if __name__ == "__main__":
    ip = lan_ip()
    print("=" * 52)
    print("  物记 网页版已启动")
    print("  电脑访问:  http://127.0.0.1:%d" % PORT)
    print("  iPhone 访问: http://%s:%d" % (ip, PORT))
    print("  （手机需与本机连同一个 Wi-Fi）")
    print("")
    print("  安卓升级：App 内 设置 → 检查更新 → 更新地址填")
    print("            http://%s:%d" % (ip, PORT))
    try:
        import json as _j
        with open("version.json", encoding="utf-8") as _f:
            _v = _j.load(_f)
        print("  当前发布版本：v%s (b%s)" % (_v.get("versionName"), _v.get("versionCode")))
    except Exception:
        print("  （尚未生成 version.json，先跑一次 apk/release.sh）")
    print("  Ctrl+C 结束")
    print("=" * 52)
    with Server(("0.0.0.0", PORT), Handler) as httpd:
        try:
            httpd.serve_forever()
        except KeyboardInterrupt:
            print("\n已停止")
