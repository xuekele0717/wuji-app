import zipfile, os, shutil

src = "app-unsigned.apk"
tmp = "app-with-dex.apk"

with zipfile.ZipFile(src, "r") as zin, zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED) as zout:
    for item in zin.infolist():
        zout.writestr(item, zin.read(item.filename))
    zout.write("dex/classes.dex", "classes.dex")

shutil.move(tmp, src)
print("dex merged")
