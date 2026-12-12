from PIL import Image, ImageDraw

S = 192
img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
d = ImageDraw.Draw(img)

# warm cream background
d.rounded_rectangle([0, 0, S - 1, S - 1], radius=44, fill=(243, 230, 211, 255))

# dark warm-brown frame
d.rounded_rectangle([30, 30, 162, 162], radius=26, fill=(74, 63, 54, 255))

# inner canvas
d.rounded_rectangle([48, 48, 144, 144], radius=14, fill=(251, 244, 232, 255))

# sun
d.ellipse([78, 66, 114, 102], fill=(233, 168, 62, 255))

# hill
d.ellipse([44, 104, 148, 168], fill=(170, 190, 140, 255))
d.rounded_rectangle([48, 48, 144, 144], radius=14, outline=None)

# re-draw inner canvas border to clip hill inside
mask = Image.new("L", (S, S), 0)
md = ImageDraw.Draw(mask)
md.rounded_rectangle([48, 48, 144, 144], radius=14, fill=255)
inner = Image.new("RGBA", (S, S), (0, 0, 0, 0))
idr = ImageDraw.Draw(inner)
idr.ellipse([78, 66, 114, 102], fill=(233, 168, 62, 255))
idr.ellipse([40, 108, 152, 176], fill=(170, 190, 140, 255))
img.paste(inner, (0, 0), mask)

img.save(r"D:\Users\Windows11\Documents\deepseek-harness\default-workspace\appinset\res\drawable\ic_launcher.png")
print("saved")
