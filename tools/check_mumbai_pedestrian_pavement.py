"""With Pillow, check a small ground-contact band along each route against the exact Mumbai WebP."""
from pathlib import Path
import re

from PIL import Image

root = Path(__file__).resolve().parent.parent
java = root / "app/src/main/java/in/bharatempire/game/MumbaiPedestrians.java"
rows = java.read_text().split("int[][] ROUTES = {", 1)[1].split("};", 1)[0]
routes = [tuple(map(int, m)) for m in re.findall(r"{(\d+), (\d+), (\d+), (\d+)}", rows)]
assert len(routes) == 15
map_path = root / "app/src/main/res/drawable-nodpi/city_map_mumbai.webp"
checks = 0
with Image.open(map_path).convert("RGB") as image:
    width, height = image.size
    assert (width, height) == (3024, 1296)
    for route, (ax, ay, bx, by) in enumerate(routes):
        for i in range(101):
            t = i / 100
            for offset_x in (-2, 0, 2):
                for offset_y in (-1, 0, 1):
                    x = int((ax + (bx - ax) * t + offset_x) * width / 1200)
                    y = int((ay + (by - ay) * t + offset_y) * height / 756)
                    r, g, b = image.getpixel((x, y))
                    warm = r >= 140 and r - g >= 10 and g - b >= 10
                    cream = r >= 224 and g >= 205 and b >= 162 and r >= g - 9 and b <= r + 6
                    assert warm or cream, (route, i, x, y, r, g, b)
                    checks += 1
print(f"Mumbai: {checks} warm paving samples passed across {len(routes)} surveyed sidewalks.")
