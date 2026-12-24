"""Mencetak tangkapan layar uji sebagai JPEG base64 di antara penanda FOTO."""
import base64, io, pathlib, sys
from PIL import Image

for f in sorted(pathlib.Path(sys.argv[1]).glob("*.png")):
    g = Image.open(f).convert("RGB")
    potret = f.stem.startswith("potret")  # untuk README, jadi lebih tajam
    g.thumbnail((720, 1700) if potret else (360, 800))
    o = io.BytesIO()
    g.save(o, "WEBP" if potret else "JPEG", quality=82 if potret else 70)
    t = base64.b64encode(o.getvalue()).decode()
    print("FOTO", f.stem)
    for i in range(0, len(t), 4000):
        print("ISI", t[i:i + 4000])
    print("AKHIR")
