"""Mencetak tangkapan layar uji sebagai JPEG base64 di antara penanda FOTO."""
import base64, io, pathlib, sys
from PIL import Image

for f in sorted(pathlib.Path(sys.argv[1]).glob("*.png")):
    g = Image.open(f).convert("RGB")
    g.thumbnail((360, 800))
    o = io.BytesIO()
    g.save(o, "JPEG", quality=70)
    t = base64.b64encode(o.getvalue()).decode()
    print("FOTO", f.stem)
    for i in range(0, len(t), 4000):
        print("ISI", t[i:i + 4000])
    print("AKHIR")
