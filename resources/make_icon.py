from PIL import Image, ImageDraw, ImageFont
import os

size = 256
img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
d = ImageDraw.Draw(img)

# rounded square background
d.rounded_rectangle([8, 8, 247, 247], radius=36, fill=(18, 49, 92, 255), outline=(0, 0, 0, 255), width=4)
# inner lighter panel
d.rounded_rectangle([34, 62, 221, 193], radius=14, fill=(32, 78, 138, 255), outline=(140, 190, 240, 255), width=3)
# chip pins
for i in range(7):
    y = 78 + i * 16
    d.rectangle([12, y, 34, y + 6], fill=(200, 215, 230, 255))
    d.rectangle([221, y, 244, y + 6], fill=(200, 215, 230, 255))
for i in range(8):
    x = 50 + i * 21
    d.rectangle([x, 36, x + 6, 62], fill=(200, 215, 230, 255))
    d.rectangle([x, 193, x + 6, 219], fill=(200, 215, 230, 255))

# text "6809"
font = None
for name in ["segoeuib.ttf", "arialbd.ttf", "tahomabd.ttf"]:
    try:
        font = ImageFont.truetype(os.path.join(r"C:\Windows\Fonts", name), 86)
        break
    except Exception:
        pass
if font is None:
    font = ImageFont.load_default()
text = "6809"
bbox = d.textbbox((0, 0), text, font=font)
w = bbox[2] - bbox[0]
h = bbox[3] - bbox[1]
d.text(((size - w) / 2 - bbox[0], (size - h) / 2 - bbox[1] - 4), text, font=font, fill=(255, 255, 255, 255))

out = r"C:\Users\nibal\Documents\MOTO6809-rebuilt\resources\icon.ico"
img.save(out, sizes=[(256, 256), (128, 128), (64, 64), (48, 48), (32, 32), (16, 16)])
img.save(r"C:\Users\nibal\Documents\MOTO6809-rebuilt\resources\icon.png")
print("icon written", os.path.getsize(out))
