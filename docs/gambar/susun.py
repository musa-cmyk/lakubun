"""Merangkai foto layar asli (hasil PotretTest) menjadi gambar README. Pakai: python3 susun.py FOLDER_FOTO"""
import base64, io, os, pathlib, re, sys
from PIL import Image
from playwright.sync_api import sync_playwright

DI = pathlib.Path(__file__).parent
WEB = DI.parent.parent / "android/app/src/main/assets/web"
FOTO = pathlib.Path(sys.argv[1])
b64 = lambda f: base64.b64encode(pathlib.Path(f).read_bytes()).decode()
foto = lambda n: f"data:image/webp;base64,{b64(FOTO / f'potret-{n}.webp')}"
kelinci = re.search(r"function kelinci\(p\)\{.*?</svg>`\}", (WEB / "index.html").read_text(), re.S).group(0)
pola = re.search(r'url\("(data:image/svg\+xml,[^"]+)"\)', (WEB / "index.html").read_text()).group(1)
GAYA = f"""<style>@font-face{{font-family:L;src:url(data:font/woff2;base64,{b64(WEB / 'lilita.woff2')})}}@font-face{{font-family:N;font-weight:700;src:url(data:font/woff2;base64,{b64(WEB / 'nunito-700.woff2')})}}
*{{box-sizing:border-box;margin:0}}body{{background:transparent;font-family:N;font-weight:700;color:#43204a}}.hp{{background:#2a1230;border-radius:56px;padding:14px;box-shadow:0 18px 40px rgba(67,32,74,.28)}}.hp img{{display:block;width:100%;border-radius:43px}}
#b{{width:1600px;height:800px;border-radius:48px;overflow:hidden;position:relative;background:#ff9fb5 url("{pola}")}}#b:before{{content:"";position:absolute;width:1000px;height:1000px;border-radius:50%;background:#ffc3d0;right:-160px;top:-60px}}#b h1{{font:400 180px/.9 L;text-shadow:0 8px 0 #fff;position:absolute;left:90px;top:320px}}#b p{{position:absolute;left:96px;top:525px;font-size:42px;line-height:1.3;width:660px}}#k{{position:absolute;left:92px;top:60px;width:230px}}
#t{{width:640px;height:132px;border-radius:44px;background:#d92f64;color:#fff;font:400 54px/126px L;text-align:center;border-bottom:8px solid #a81f4a}}
.l{{width:560px;padding:20px 30px 50px}}.n{{width:560px;height:1190px;padding:20px 30px 50px}}.n div{{height:100%;border-radius:56px;background:#ff9fb5 url("{pola}");display:flex;flex-direction:column;justify-content:center;padding:26px;overflow:hidden;position:relative}}.n section{{height:150px;overflow:hidden;border-radius:26px;box-shadow:0 14px 30px rgba(67,32,74,.3);background:#eee}}.n img{{width:490px;margin:-256px 0 0 -21px}}.n svg{{width:300px;margin:0 auto -8px}}</style>"""

def main():
    with sync_playwright() as p:
        g = p.chromium.launch(executable_path=os.environ.get("CHROME"), args=["--no-sandbox"]).new_page(viewport={"width": 1700, "height": 1300})
        def simpan(isi, pilih, nama, lebar):
            g.set_content(GAYA + isi + f"<script>var nk=0;{kelinci};document.querySelectorAll('[data-k]').forEach(e=>e.innerHTML=kelinci(e.dataset.k))</script>")
            g.evaluate("document.fonts.ready"); g.wait_for_timeout(400)
            im = Image.open(io.BytesIO(g.locator(pilih).screenshot(omit_background=True)))
            im.thumbnail((lebar, 4000)); im.save(DI / f"{nama}.webp", quality=86, method=6)
            print(nama, im.size, (DI / f"{nama}.webp").stat().st_size // 1024, "KB")
        hp = lambda n, gaya="": f'<div class="hp" style="{gaya}"><img src="{foto(n)}"></div>'
        simpan(f'<div id="b"><div id="k" data-k="senang"></div><h1>Lakubun</h1><p>Catatan penjualan harian untuk pedagang kecil. Cukup satu angka sehari.</p>' + hp("beranda", "position:absolute;width:400px;left:840px;top:70px;transform:rotate(-4deg)") + hp("laporan", "position:absolute;width:400px;left:1165px;top:150px;transform:rotate(4deg)") + "</div>", "#b", "banner", 1600)
        simpan('<div id="t">Unduh untuk Android</div>', "#t", "unduh", 640)
        for n in ("catat", "beranda", "laporan", "untung", "gelap"):
            simpan(f'<div class="l">{hp(n)}</div>', ".l", n, 560)
        # Hanya bagian notifikasi Lakubun yang ditampilkan; notifikasi sistem emulator di bawahnya dipotong.
        simpan(f'<div class="n"><div><span data-k="senang" style="display:block;text-align:center"></span><section><img src="{foto("notifikasi")}"></section></div></div>', ".n", "notifikasi", 560)

main()
