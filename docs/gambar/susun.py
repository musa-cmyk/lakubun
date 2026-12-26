"""Merangkai foto layar asli (hasil PotretTest) menjadi gambar README. Pakai: python3 susun.py FOLDER_FOTO"""
import base64, io, os, pathlib, sys
from PIL import Image
from playwright.sync_api import sync_playwright

DI = pathlib.Path(__file__).parent
WEB = DI.parent.parent / "android/app/src/main/assets/web"
FOTO = pathlib.Path(sys.argv[1])
b64 = lambda f: base64.b64encode(pathlib.Path(f).read_bytes()).decode()
foto = lambda n: f"data:image/webp;base64,{b64(FOTO / f'potret-{n}.webp')}"
cup = '<svg viewBox="20 8 68 86"><path d="M57 34L61 19L71 16" fill="none" stroke="#f5943a" stroke-width="5.5" stroke-linecap="round" stroke-linejoin="round"/><rect x="28" y="33" width="52" height="8" rx="4" fill="#fff"/><path d="M32.5 45H75.5L71.6 83.5A6.5 6.5 0 0 1 65.1 89.5H42.9A6.5 6.5 0 0 1 36.4 83.5Z" fill="#fff"/></svg>'
GAYA = f"""<style>@font-face{{font-family:J;font-weight:200 800;src:url(data:font/woff2;base64,{b64(WEB / 'jakarta.woff2')})}}
*{{box-sizing:border-box;margin:0}}body{{background:transparent;font-family:J;font-weight:600;color:#fff}}.hp{{background:#0a1712;border-radius:56px;padding:12px;box-shadow:0 20px 44px rgba(8,28,20,.34)}}.hp img{{display:block;width:100%;border-radius:45px}}
#b{{width:1600px;height:800px;border-radius:48px;overflow:hidden;position:relative;background:#0f4a38}}#b h1{{font-weight:800;font-size:150px;line-height:1;letter-spacing:-7px;position:absolute;left:88px;top:330px}}#b p{{position:absolute;left:96px;top:510px;font-size:38px;line-height:1.4;width:600px;color:#d5e5dd}}#k{{position:absolute;left:92px;top:90px;width:165px}}
#t{{width:640px;height:132px;border-radius:36px;background:#f5943a;color:#14211b;font-weight:800;font-size:46px;letter-spacing:-1.4px;line-height:130px;text-align:center}}
.l{{width:560px;padding:20px 30px 50px}}.n{{width:560px;height:1190px;padding:20px 30px 50px}}.n div{{height:100%;border-radius:56px;background:#0f4a38;display:flex;flex-direction:column;justify-content:center;padding:26px;overflow:hidden}}.n section{{height:150px;overflow:hidden;border-radius:26px;box-shadow:0 14px 30px rgba(0,0,0,.3);background:#eee}}.n img{{width:490px;margin:-256px 0 0 -21px}}.n svg{{width:150px;margin:0 auto 60px}}</style>"""

def main():
    with sync_playwright() as p:
        g = p.chromium.launch(executable_path=os.environ.get("CHROME"), args=["--no-sandbox"]).new_page(viewport={"width": 1700, "height": 1300})
        def simpan(isi, pilih, nama, lebar):
            g.set_content(GAYA + isi)
            g.evaluate("document.fonts.ready"); g.wait_for_timeout(400)
            im = Image.open(io.BytesIO(g.locator(pilih).screenshot(omit_background=True)))
            im.thumbnail((lebar, 4000)); im.save(DI / f"{nama}.webp", quality=86, method=6)
            print(nama, im.size, (DI / f"{nama}.webp").stat().st_size // 1024, "KB")
        hp = lambda n, gaya="": f'<div class="hp" style="{gaya}"><img src="{foto(n)}"></div>'
        simpan(f'<div id="b"><div id="k">{cup}</div><h1>Lakubun</h1><p>Catatan penjualan harian untuk pedagang kecil. Cukup satu angka sehari.</p>' + hp("beranda", "position:absolute;width:400px;left:840px;top:70px;transform:rotate(-4deg)") + hp("laporan", "position:absolute;width:400px;left:1165px;top:150px;transform:rotate(4deg)") + "</div>", "#b", "banner", 1600)
        simpan('<div id="t">Unduh untuk Android</div>', "#t", "unduh", 640)
        for n in ("berkala", "bon", "catat", "beranda", "laporan", "untung", "gelap"):
            simpan(f'<div class="l">{hp(n)}</div>', ".l", n, 560)
        # Hanya bagian notifikasi Lakubun yang ditampilkan; notifikasi sistem emulator di bawahnya dipotong.
        simpan(f'<div class="n"><div>{cup}<section><img src="{foto("notifikasi")}"></section></div></div>', ".n", "notifikasi", 560)

main()
