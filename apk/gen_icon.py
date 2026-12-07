import os, math
from PIL import Image, ImageDraw

S = 192
img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
px = img.load()
# 暖陶对角渐变
c1 = (243, 224, 210)
c2 = (201, 123, 90)
c3 = (140, 74, 52)
for y in range(S):
    for x in range(S):
        t = (x / S * 0.45 + y / S * 0.55)
        if t < 0.5:
            k = t / 0.5
            r = int(c1[0] + (c2[0] - c1[0]) * k)
            g = int(c1[1] + (c2[1] - c1[1]) * k)
            b = int(c1[2] + (c2[2] - c1[2]) * k)
        else:
            k = (t - 0.5) / 0.5
            r = int(c2[0] + (c3[0] - c2[0]) * k)
            g = int(c2[1] + (c3[1] - c2[1]) * k)
            b = int(c2[2] + (c3[2] - c2[2]) * k)
        px[x, y] = (r, g, b, 255)

# 圆角遮罩
mask = Image.new("L", (S, S), 0)
ImageDraw.Draw(mask).rounded_rectangle([0, 0, S - 1, S - 1], radius=44, fill=255)
img.putalpha(mask)

d = ImageDraw.Draw(img)
# 玻璃卡片
d.rounded_rectangle([34, 62, S - 34, S - 62], radius=26, fill=(255, 255, 255, 56),
                    outline=(255, 255, 255, 190), width=3)
# 三层"堆叠物品"横条
for i, w in enumerate([86, 106, 70]):
    y0 = 84 + i * 26
    d.rounded_rectangle([S // 2 - w // 2, y0, S // 2 + w // 2, y0 + 14], radius=7,
                        fill=(255, 255, 255, 130 if i == 1 else 80))

os.makedirs("res/mipmap-xxhdpi", exist_ok=True)
img.save("res/mipmap-xxhdpi/ic_launcher.png")
print("icon ok")
