"""Uji halaman Lakubun di Chromium, sebagai web biasa dan dengan jembatan Android tiruan."""
import datetime as D, os, pathlib, sys
from playwright.sync_api import sync_playwright

HAL = (pathlib.Path(__file__).parent.parent / "android/app/src/main/assets/web/index.html").as_uri()
TIRUAN = """(()=>{const p=JSON.parse(localStorage.getItem('hp')||'{"rev":0,"data":{"v":2,"rec":{}}}'),tulis=()=>localStorage.setItem('hp',JSON.stringify(p));
window.HP=p;window.PANGGIL=[];let ingat={aktif:false,jam:'20:00',izin:true};window.INFOHP={info:null,rilis:null};
window.LakubunAndroid={muat:()=>JSON.stringify(p),simpan:(j,r)=>{if(window.PENUH)return -2;if(r!==p.rev)return -1;p.data=JSON.parse(j);p.rev++;tulis();return p.rev},tujuan:()=>window.TUJUAN||'',aplikasi:()=>'{"versi":"0.10.5","ukuran":"2,1 MB"}',info:()=>JSON.stringify(INFOHP),periksa:x=>PANGGIL.push('periksa'+x),
ingat:()=>JSON.stringify(ingat),aturIngat:(a,j)=>{ingat={...ingat,aktif:a,jam:j}},pengaturanHp:()=>PANGGIL.push('hp'),buka:u=>PANGGIL.push(u),bagikanTeks:t=>PANGGIL.push(t),bagikanLink:()=>PANGGIL.push('link'),bagikanApk:()=>PANGGIL.push('apk'),cadangkan:t=>PANGGIL.push(t),pilihCadangan:()=>PANGGIL.push("pilih")}})();"""
galat = []

def sama(a, b, ket):
    print(("ok   " if a == b else "GAGAL"), ket, "" if a == b else f"{a!r} != {b!r}")
    if a != b: galat.append(ket)

def buka(b, android, awal=""):
    k = b.new_context(viewport={"width": 360, "height": 740}, timezone_id="Asia/Jakarta")
    g = k.new_page()
    g.on("pageerror", lambda e: galat.append(str(e)) or print("GALAT", e))
    g.clock.install(time=D.datetime(2026, 12, 24, 14, 0, tzinfo=D.timezone.utc))
    g.add_init_script("sessionStorage.setItem('lakubun-buka','1');" + (TIRUAN if android else "") + awal)
    g.goto(HAL)
    return g

with sync_playwright() as p:
    b = p.chromium.launch(executable_path=os.environ.get("CHROME"), args=["--no-sandbox"])
    for android in (False, True):
        g = buka(b, android); t = g.inner_text; n = "Android" if android else "Web"
        g.click("#mulai"); g.click("#simpan"); sama(t("#err"), "Isi dulu dapat berapa.", n + ": kosong ditolak")
        g.fill("#tot", "195"); g.click('[data-k="Hujan"]'); g.click('[data-k="Buka setengah hari"]'); g.fill("#belanja", "90000"); g.click("#simpan"); g.click("#ya")
        sama(t("#dapat"), "Rp195.000", n + ": 195 menjadi Rp195.000")
        g.reload(); sama(t("#dapat"), "Rp195.000", n + ": tetap ada setelah dibuka lagi")
        g.click("#mulai"); sama("Hujan, Buka setengah hari" in t("#rinci"), True, n + ": dua kondisi")
        g.click("#hapus"); g.click("#undo"); sama(t("#dapat"), "Rp195.000", n + ": hapus dibatalkan")
        g.click("nav [data-t=lainnya]"); g.click("#contoh"); sama("turun" in t("#sb"), True, n + ": saran di data contoh"); g.click("#keluar"); sama(t("#dapat"), "Rp195.000", n + ": contoh tidak mengubah catatan")
        for x in ("beranda", "laporan", "untung", "lainnya"):
            g.click(f"nav [data-t={x}]"); sama(g.evaluate("document.documentElement.scrollWidth"), 360, f"{n}: {x} tidak melebar")
    # Android
    t = g.inner_text; js = g.evaluate
    js("()=>{HP.data.rec['2026-12-23']={mode:'total',tot:50000,kets:[],ket:'Biasa'};HP.rev++}")
    g.fill("#usaha", "Es Teh Uji"); sama(js("[HP.data.usaha,HP.data.rec['2026-12-23'].tot,HP.data.rec['2026-12-24'].tot]"), ["Es Teh Uji", 50000, 195000], "bentrok: isian notifikasi tidak tertimpa")
    js("()=>{HP.data.rec['2026-12-22']={mode:'total',tot:70000,kets:[],ket:'Biasa'};HP.rev++;Lakubun.muatUlang()}"); g.click("nav [data-t=laporan]"); sama("70.000" in t("#daf"), True, "isian notifikasi langsung tampil")
    g.click("nav [data-t=beranda]"); g.click("#tawarya"); g.fill("#jam", "21:30"); sama(g.evaluate("scrollTo(0,400),document.querySelector('header').getBoundingClientRect().top"), 0, "judul atas tetap terlihat"); g.click("#ingatb"); sama(t("#ingatt"), "Aktif tiap hari sekitar jam 21:30.", "pengingat dinyalakan")
    sama(js("Lakubun.kembali()"), True, "kembali dari Lainnya"); sama(js("Lakubun.kembali()"), False, "kembali dari Beranda menutup"); sama(g.is_visible("#tawar"), False, "tawaran tidak muncul lagi")
    js("()=>{INFOHP={info:{announcements:[{id:'a',type:'penting',title:'Halo <b>',body:'Isi',date:'2026-12-24'},{id:'b',title:'Lama',body:'x',date:'2026-12-01',maxVersion:'0.10.1'}],donation:{saweria:'javascript:alert(1)',message:'Dukung'}},rilis:{versi:'0.10.9',url:'https://github.com/x.apk',tanggal:'2026-12-24',catatan:'Baru'}};Lakubun.terima()}")
    sama(t("#dpj"), "Halo <b>", "pesan penting muncul sebagai teks"); g.click("#dpen button"); js("Lakubun.terima()"); sama(g.is_visible("#dpen"), False, "pesan penting hanya sekali")
    sama(t("#bdg"), "2", "lonceng: update dan satu info"); g.click("#lonceng"); sama("Lama" in t("#inf"), False, "info untuk versi lama disaring"); g.click("#inf [data-url]"); sama(js("PANGGIL.pop()"), "https://github.com/x.apk", "tombol unduh"); sama(js("dl.href"), "https://saweria.co/pixeldev", "tautan donasi tidak aman diganti")
    g.click("#balik"); g.click("#bagi"); g.click("#apk"); sama(js("PANGGIL.pop()"), "apk", "kirim APK")
    g.click("nav [data-t=lainnya]"); g.click("#cad"); c = js("PANGGIL.pop()"); js("()=>{for(const k in HP.data.rec)delete HP.data.rec[k];HP.rev++;Lakubun.muatUlang()}"); js("c=>Lakubun.pulihkan(c)", c); sama(js("Object.keys(HP.data.rec).length"), 3, "cadangan pulih utuh")
    js("Lakubun.pulihkan('rusak')"); sama("tidak terbaca" in t("#toast"), True, "cadangan rusak ditolak")
    js("Lakubun.buka('2026-12-23')"); sama(t("#ru"), "Rp50.000", "membuka hari dari notifikasi")
    js("PENUH=1"); g.click("#ubah"); g.fill("#tot", "60000"); g.click("#simpan"); sama("Gagal menyimpan" in t("#toast"), True, "memori penuh diberitahukan")
    g = buka(b, True, "TUJUAN='2026-12-23';"); sama(g.inner_text("#q"), "Kemarin dapat berapa?", "notifikasi membuka hari yang kosong")
    b.close()
print("GAGAL:" if galat else "Semua lolos", *galat, sep="\n"); sys.exit(bool(galat))
