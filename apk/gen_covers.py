import os
from PIL import Image, ImageDraw, ImageFilter

W, H = 900, 675
os.makedirs("covers", exist_ok=True)


def grad(c1, c2):
    img = Image.new("RGB", (W, H), c1)
    d = ImageDraw.Draw(img)
    for y in range(H):
        k = y / H
        d.line([(0, y), (W, y)], fill=(
            int(c1[0] + (c2[0] - c1[0]) * k),
            int(c1[1] + (c2[1] - c1[1]) * k),
            int(c1[2] + (c2[2] - c1[2]) * k)))
    return img


def soft(img):
    # 柔光高光
    layer = Image.new("L", (W, H), 0)
    d = ImageDraw.Draw(layer)
    d.ellipse([-160, -260, 520, 300], fill=90)
    layer = layer.filter(ImageFilter.GaussianBlur(120))
    white = Image.new("RGB", (W, H), (255, 255, 255))
    return Image.composite(white, img, layer)


def save(img, name):
    img = soft(img)
    img.save(os.path.join("covers", name), quality=86)
    print("cover", name)


# 键盘
img = grad((238, 236, 232), (206, 202, 196))
d = ImageDraw.Draw(img)
d.rounded_rectangle([120, 235, 780, 445], radius=34, fill=(250, 250, 252))
for r in range(4):
    for c in range(11):
        x = 155 + c * 55
        y = 268 + r * 42
        d.rounded_rectangle([x, y, x + 44, y + 30], radius=8, fill=(214, 216, 222) if r < 3 else (198, 200, 208))
save(img, "kb.jpg")

# 耳机
img = grad((228, 231, 236), (176, 182, 192))
d = ImageDraw.Draw(img)
d.arc([250, 150, 650, 550], start=180, end=360, fill=(52, 56, 64), width=44)
d.rounded_rectangle([225, 330, 320, 500], radius=40, fill=(52, 56, 64))
d.rounded_rectangle([580, 330, 675, 500], radius=40, fill=(52, 56, 64))
save(img, "headphone.jpg")

# 书桌
img = grad((236, 226, 214), (198, 178, 160))
d = ImageDraw.Draw(img)
d.rounded_rectangle([150, 200, 750, 270], radius=14, fill=(150, 106, 70))
d.rounded_rectangle([190, 270, 230, 540], radius=8, fill=(126, 88, 58))
d.rounded_rectangle([670, 270, 710, 540], radius=8, fill=(126, 88, 58))
d.rounded_rectangle([250, 330, 650, 400], radius=8, fill=(160, 116, 78))
save(img, "desk.jpg")

# 咖啡壶
img = grad((240, 232, 222), (208, 190, 172))
d = ImageDraw.Draw(img)
d.ellipse([330, 250, 570, 490], fill=(250, 250, 252), outline=(196, 172, 148), width=8)
d.ellipse([380, 300, 520, 440], fill=(86, 54, 34))
d.line([[560, 340], [660, 300], [640, 360]], fill=(196, 172, 148), width=18)
save(img, "coffee.jpg")

# 腕表
img = grad((232, 233, 238), (176, 178, 190))
d = ImageDraw.Draw(img)
d.rounded_rectangle([400, 90, 500, 585], radius=44, fill=(70, 66, 66))
d.ellipse([320, 220, 580, 480], fill=(246, 247, 250), outline=(150, 152, 160), width=10)
d.ellipse([395, 295, 505, 405], fill=(212, 190, 150))
d.line([450, 350, 450, 300], fill=(60, 60, 66), width=8)
d.line([450, 350, 495, 375], fill=(60, 60, 66), width=8)
save(img, "watch.jpg")

# 相机
img = grad((228, 226, 222), (168, 166, 164))
d = ImageDraw.Draw(img)
d.rounded_rectangle([210, 250, 690, 500], radius=26, fill=(48, 48, 52))
d.ellipse([360, 285, 540, 465], fill=(30, 30, 34), outline=(200, 200, 206), width=10)
d.ellipse([415, 340, 485, 410], fill=(90, 120, 150))
d.rounded_rectangle([255, 205, 350, 255], radius=10, fill=(48, 48, 52))
save(img, "camera.jpg")

# 平板
img = grad((236, 238, 244), (188, 192, 204))
d = ImageDraw.Draw(img)
d.rounded_rectangle([230, 150, 670, 540], radius=26, fill=(38, 40, 46))
d.rounded_rectangle([252, 172, 648, 518], radius=14, fill=(72, 110, 150))
save(img, "tablet.jpg")
