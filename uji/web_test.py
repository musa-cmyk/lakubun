"""Uji halaman Lakubun di Chromium, sebagai web biasa dan dengan jembatan Android tiruan."""
import datetime as D, os, pathlib, sys
from playwright.sync_api import sync_playwright

HAL = (pathlib.Path(__file__).parent.parent / "android/app/src/main/assets/web/index.html").as_uri()
TIRUAN = """(()=>{const p=JSON.parse(localStorage.getItem('hp')||'{"rev":0,"data":{"v":2,"rec":{}}}'),tulis=()=>localStorage.setItem('hp',JSON.stringify(p));
window.HP=p;window.PANGGIL=[];let ingat={aktif:false,jam:'20:00',izin:true};window.INFOHP={info:null,rilis:null};
let ak=window.AKUN={masuk:!window.TANPA,email:'uji@contoh.id',keadaan:'OK',terakhir:1798120000000,tertunda:false};
window.LakubunAndroid={akun:()=>JSON.stringify(window.AKUN),masuk:()=>PANGGIL.push('masuk'),keluarAkun:()=>PANGGIL.push('keluar'),salinSekarang:()=>PANGGIL.push('salin'),pembukaSelesai:()=>{window.SELESAI=1},tema:t=>{window.TEMA=t},muat:()=>JSON.stringify(p),simpan:(j,r)=>{if(window.PENUH)return -2;if(r!==p.rev)return -1;p.data=JSON.parse(j);p.rev++;tulis();return p.rev},tujuan:()=>window.TUJUAN||'',aplikasi:()=>'{"versi":"0.10.5","ukuran":"2,1 MB"}',info:()=>JSON.stringify(INFOHP),periksa:x=>PANGGIL.push('periksa'+x),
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
    g.add_init_script("sessionStorage.setItem('lakubun-buka','1');" + awal + (TIRUAN if android else ""))
    g.goto(HAL)
    return g

with sync_playwright() as p:
    b = p.chromium.launch(executable_path=os.environ.get("CHROME"), args=["--no-sandbox"])
    for android in (False, True):
        g = buka(b, android); t = g.inner_text; n = "Android" if android else "Web"
        g.click("#kedua"); g.click("#simpan"); sama(t("#err"), "Isi dulu dapat berapa.", n + ": kosong ditolak")
        g.fill("#tot", "195"); g.click('[data-k="Hujan"]'); g.click('[data-k="Buka setengah hari"]'); g.fill("#belanja", "90000"); g.click("#simpan"); g.click("#ya")
        sama(t("#dapat"), "Rp195.000", n + ": 195 menjadi Rp195.000")
        g.reload(); sama(t("#dapat"), "Rp195.000", n + ": tetap ada setelah dibuka lagi")
        g.click("nav [data-t=lainnya]"); g.fill("#tbn", "Gorengan <b>"); g.click("#tbf button"); sama("Gorengan <b>" in t("#jl"), True, n + ": tambah yang dijual")
        g.click("nav [data-t=beranda]"); g.click("#mulai"); g.click("#ubah"); sama(["gorengan <b>" in t("#tth"), g.locator("#form input[inputmode=numeric]").count(), g.input_value("#tot")], [True, 2, "195.000"], n + ": tetap satu angka"); g.click("#simpan")
        g.click("nav [data-t=lainnya]"); g.click("#jl [data-h='3']"); sama("Gorengan" in t("#jl"), False, n + ": hapus yang dijual"); g.click("nav [data-t=beranda]")
        g.click("nav [data-t=lainnya]"); w = lambda: g.evaluate("getComputedStyle(document.body).backgroundColor"); g.click("#tema [data-m=gelap]"); sama(w(), "rgb(14, 22, 19)", n + ": tema gelap"); g.reload(); sama(w(), "rgb(14, 22, 19)", n + ": tema diingat")
        g.emulate_media(color_scheme="dark"); g.click("nav [data-t=lainnya]"); g.click("#tema [data-m=terang]"); sama(w(), "rgb(245, 247, 245)", n + ": terang walau HP gelap"); g.click("#tema [data-m=hp]"); sama(w(), "rgb(14, 22, 19)", n + ": mengikuti HP"); g.emulate_media(color_scheme="light"); sama(w(), "rgb(245, 247, 245)", n + ": ikut saat HP berubah"); sama(g.get_attribute("#tema [data-m=hp]", "aria-pressed"), "true", n + ": pilihan tema terlihat"); g.click("nav [data-t=beranda]")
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
    # Uang masuk berkala dan tutup jualan
    for android in (False, True):
        g = buka(b, android); t = g.inner_text; js = g.evaluate; n = "Android" if android else "Web"
        g.click("#mulai"); sama([g.is_visible("#uc"), "menu Untung" in t("#ujt")], [False, True], n + ": tanpa harga cukup uang"); g.click("#tsimpan"); sama(t("#terr"), "Isi dulu uangnya.", n + ": uang masuk kosong ditolak")
        g.fill("#um", "45"); g.click("#tsimpan"); g.click("#tya"); sama([t("#dapat"), t("#kedua"), t("#kata").startswith("1 catatan, terakhir jam")], ["Rp45.000", "Tutup jualan", True], n + ": sementara tampil")
        g.click("nav [data-t=untung]"); g.fill("#mh", "3000"); g.click("nav [data-t=catat]"); g.fill("#uj", "2"); sama(g.input_value("#um"), "6.000", n + ": jumlah cup dihitung"); g.click("#tsimpan"); sama([t("#dapat"), "2 es teh" in t("#cmb")], ["Rp51.000", True], n + ": dua catatan dijumlah")
        g.reload(); g.click("#cmb button >> nth=0"); g.fill("#um", "7000"); sama(g.input_value("#uj"), "", n + ": uang diubah, jumlah cup kosong"); g.click("#tsimpan"); sama(t("#dapat"), "Rp52.000", n + ": catatan diubah, bukan ditambah")
        g.click("#mulai"); g.fill("#um", "9000"); g.click("#tsimpan"); g.click("#cmb button >> nth=0"); g.click("#thapus"); sama(t("#dapat"), "Rp52.000", n + ": catatan dihapus"); g.click("#undo"); sama(t("#dapat"), "Rp61.000", n + ": hapus dibatalkan"); g.click("#cmb button >> nth=0"); g.click("#thapus")
        g.click("nav [data-t=laporan]"); sama("belum dihitung" in t("#daf"), True, n + ": laporan menandai belum dihitung")
        g.click("nav [data-t=beranda]"); g.click("#kedua"); sama([t("#q"), g.input_value("#tot"), g.locator("[data-k='Tidak jualan']").count()], ["Setelah dihitung, dapat berapa?", "", 0], n + ": menutup tanpa bocoran jumlah")
        g.fill("#tot", "47000"); g.click("#simpan"); sama([t("#dcj"), "Rp47.000, catatan Rp52.000" in t("#dci")], ["Kurang Rp5.000", True], n + ": kurang"); g.click("#dcu"); g.fill("#tot", "60000"); g.click("#simpan"); sama(t("#dcj"), "Lebih Rp8.000", n + ": lebih"); g.click("#dcu"); g.fill("#tot", "52000"); g.click("#simpan"); sama(t("#dcj"), "Uangnya pas", n + ": pas"); g.click("#dcek [data-tt]")
        sama([t("#dapat"), g.is_visible("#kedua"), "Pas dengan catatan" in t("#kata")], ["Rp52.000", False, True], n + ": sudah ditutup"); g.click("#mulai"); sama(["2 es teh" in t("#rb"), "Hasil dihitung" in t("#rb")], [False, True], n + ": rincian hari")
        g.click("#lanjut"); sama(t("#kedua"), "Tutup jualan", n + ": dibuka lagi"); sama(js("document.documentElement.scrollWidth"), 360, n + ": tidak melebar"); g.click("nav [data-t=catat]"); sama(js("document.documentElement.scrollWidth"), 360, n + ": layar tambah tidak melebar")
    js("()=>{const r=HP.data.rec['2026-12-24'];r.masuk.push({i:'lain',t:Date.now(),r:8000});r.tot+=8000;HP.rev++;Lakubun.muatUlang()}"); g.fill("#um", "10000"); g.click("#tsimpan"); sama(t("#dapat"), "Rp70.000", "catatan dari HP lain tidak hilang")
    js("()=>{const r=HP.data.rec['2026-12-24'];HP.data.rec['2026-12-23']=r;delete HP.data.rec['2026-12-24'];HP.rev++;Lakubun.muatUlang()}"); sama([t("#lupat"), t("#ht")], ["1 hari belum selesai dicatat", "Belum dicatat"], "kemarin lupa ditutup"); g.click("#lupab button"); sama(t("#q"), "Setelah dihitung, dapat berapa?", "kemarin bisa ditutup")
    # Bon pembeli
    for n, a in (("web", False), ("android", True)):
        g = buka(b, a); t = g.inner_text; js = g.evaluate; lebar = lambda k: sama(js("document.documentElement.scrollWidth"), 360, f"{n}: {k} tidak melebar")
        def ngebon(nama, uang, tgl=None, lagi=False):
            g.fill("#nn", nama); g.fill("#nu", uang)
            if tgl: g.fill("#nt", tgl)
            g.click("#nlagi" if lagi else "#nsim .go")
        sama(g.is_visible("#kb"), False, n + ": tanpa bon kartu tidak muncul")
        g.click("nav [data-t=catat]"); g.click("#tambah [data-v=bon]"); sama(g.is_visible("#ngebon"), True, n + ": pindah ke bon"); lebar("layar bon baru")
        g.click("#nsim .go"); sama("namanya" in t("#nerr"), True, n + ": nama wajib")
        ngebon("Bu Sri", "25"); sama(t("#nya"), "Rp25.000", n + ": angka kecil ditanyakan"); g.click("#nya")
        sama([g.is_visible("#kb"), t("#kbt"), t("#ht")], [True, "Rp25.000", "Belum dicatat"], n + ": bon bukan uang masuk")
        g.click("#kbs"); g.click("#btb"); ngebon("Pak Joko", "20000", "2026-12-10", True); sama([g.input_value("#nn"), g.input_value("#nt"), g.is_visible("#ngebon")], ["", "2026-12-10", True], n + ": bon lama beruntun, tanggal tetap")
        ngebon("Mas Agus", "7000", "2026-12-20", True); g.fill("#nn", "bu sri "); sama("masih punya bon Rp25.000" in t("#ni"), True, n + ": sisa lama ditampilkan"); ngebon("bu  sri", "5000", "2026-12-24")
        sama([t("#bt1"), "3 orang" in t("#bt2"), "14 hari lalu" in t("#bt2"), t("#bdf button >> nth=0").split("\n")[0], g.locator("#bdf button").count()], ["Rp57.000", True, True, "Bu Sri", 3], n + ": rekap, nama sama disatukan"); lebar("daftar bon")
        g.click("[data-u=lama]"); sama(t("#bdf button >> nth=0").split("\n")[0], "Pak Joko", n + ": urut terlama")
        js("document.getElementById('toast').hidden=true"); g.click("#brk")
        if not a: g.wait_for_selector("#toast:not([hidden])")
        r = js("PANGGIL.pop()") if a else g.input_value("#teks"); sama(["1. Pak Joko: Rp20.000 (1 bon, sejak 10 Desember)" in str(r), "Bu Sri: Rp30.000 (2 bon" in str(r), "Jumlah 3 orang: Rp57.000" in str(r)], [True] * 3, n + ": isi rekap bon")
        if not a and g.is_visible("#lainnya"): g.click("#lbk")
        g.click("#bdf button >> text=Bu Sri"); g.click("#osb"); g.fill("#osu", "50000"); g.click("#osk"); sama("Sisa bonnya Rp30.000" in t("#oerr"), True, n + ": tidak bisa lebih dari sisa")
        g.fill("#osu", "10000"); g.click("#osk"); sama([t("#os"), g.locator("#orw button").count()], ["Rp20.000", 3], n + ": bayar sebagian"); lebar("orang")
        g.click("#undo"); sama(t("#bt1"), "Rp57.000", n + ": bayar dibatalkan"); g.click("#bdf button >> text=Bu Sri"); g.click("#osb"); g.fill("#osu", "10000"); g.click("#osk")
        g.click("#orw button >> text=5.000"); sama(g.is_visible("#dhb"), True, n + ": hapus ditanya dulu"); g.click("#dhb [data-tt]"); g.click("#orw button >> nth=2"); sama("sudah dibayar" in t("#toast"), True, n + ": bon terbayar tidak bisa dihapus")
        g.click("#ogn"); g.fill("#dnn", "Bu Sri Wahyuni"); g.click("#dnf .go"); sama(t("#jd"), "Bu Sri Wahyuni", n + ": ganti nama")
        g.click("#oln"); sama([g.is_visible("#bon"), t("#bt1"), "Bu Sri Wahyuni" in t("#bll")], [True, "Rp27.000", True], n + ": lunas")
        g.click("#balik"); g.click("nav [data-t=beranda]"); sama([t("#dapat"), "Bayar bon Bu Sri Wahyuni" in t("#cmb")], ["Rp30.000", True], n + ": bayaran jadi uang masuk hari ini")
        g.click("#kedua"); sama(["Bayaran bon Rp30.000 ikut" in t("#tth"), "Bon baru Rp30.000 jangan" in t("#tth")], [True, True], n + ": pengingat saat tutup")
        g.fill("#tot", "200000"); g.click("#simpan"); sama([g.is_visible("#dcek"), t("#dapat")], [False, "Rp200.000"], n + ": hanya bayaran bon, tidak ada perbandingan")
        g.click("#kbd button >> text=Mas Agus"); g.click("#oln"); g.click("#balik"); sama(t("#dapat"), "Rp207.000", n + ": bayar setelah tutup menambah total")
        g.click("nav [data-t=lainnya]"); g.click("#lbk"); g.click("#bll button >> text=Mas Agus"); g.click("#orw button >> nth=0"); g.click("#dhy"); g.click("#balik"); g.click("#balik"); g.click("nav [data-t=beranda]"); sama([t("#dapat"), t("#kbt")], ["Rp200.000", "Rp27.000"], n + ": hapus bayaran mengembalikan keduanya")
        g.click("nav [data-t=laporan]"); sama(["Rp30.000" in t("#lbd"), "2 orang" in t("#lbd")], [True, True], n + ": bon di laporan"); lebar("laporan dengan bon")
        g.reload(); sama(t("#kbt"), "Rp27.000", n + ": bon tersimpan")
        g.click("nav [data-t=lainnya]"); g.click("#contoh"); g.click("#kbd button >> nth=0"); g.click("#oln"); g.click("#balik"); g.click("#keluar"); sama(t("#kbt"), "Rp27.000", n + ": bon contoh tidak menyentuh bon asli")
    js("()=>{HP.data.bon={...HP.data.bon,lain:{n:'Pak Dhe',r:9000,t:Date.now(),h:'2026-12-24'}};HP.rev++}"); g.click("#kbs"); g.click("#btb"); ngebon("Mbak Rin", "4000"); sama([t("#bt1"), js("Object.values(HP.data.bon).filter(x=>x.n==='Pak Dhe').length")], ["Rp40.000", 1], "bon dari HP lain tidak tertimpa")
    g.click("#btb"); g.fill("#nn", "<b>x</b>"); g.fill("#nu", "3000"); g.click("#nsim .go"); sama("<b>x</b>" in t("#bdf"), True, "nama tampil sebagai teks")
    # Akun Google
    g = buka(b, True, "TANPA=1;"); t = g.inner_text; js = g.evaluate
    g.click("#mulai"); sama(g.is_visible("#mgo"), True, "tanpa akun: diminta masuk"); g.click("#mgo"); sama(js("PANGGIL.pop()"), "masuk", "tombol masuk"); js("Lakubun.gagalMasuk('izin')"); sama("belum dicentang" in t("#merr"), True, "izin ditolak dijelaskan")
    sama(js("document.documentElement.scrollWidth"), 360, "layar masuk tidak melebar")
    g.click("#mlihat"); g.click("nav [data-t=catat]"); sama(g.is_visible("#rinci") or g.is_visible("#catat"), True, "contoh bisa dibuka tanpa akun"); js("Lakubun.kembali()"); g.click("#keluar")
    g.click("nav [data-t=catat]"); js("()=>{AKUN.masuk=true;AKUN.tertunda=true;Lakubun.masuk()}"); sama(g.is_visible("#um"), True, "setelah masuk langsung mencatat"); g.click("#ttotal"); g.fill("#tot", "150000"); g.click("#simpan"); sama("Menunggu disalin" in t("#tersalin"), True, "keadaan salinan tampil")
    js("()=>{AKUN.keadaan='IZIN';Lakubun.akun()}"); g.click("nav [data-t=lainnya]"); sama([g.is_visible("#akm"), t("#akm")], [True, "Sambungkan lagi"], "izin dicabut: sambungkan lagi"); g.click("#akk"); sama("belum tersalin" in t("#dkt"), True, "peringatan sebelum keluar"); g.click("#dky"); sama(js("PANGGIL.pop()"), "keluar", "keluar akun")
    js("()=>{HP.data.bentrok={'2026-12-24':{mode:'total',tot:99000,kets:[],cat:''}};HP.rev++;Lakubun.muatUlang()}"); sama(t("#bedab").split("\n"), ["Rp150.000", "Rp99.000"], "dua HP berbeda ditanyakan"); g.click("#bedab [data-i='1']"); sama([t("#dapat"), g.is_visible("#beda"), js("JSON.stringify(HP.data.bentrok)")], ["Rp99.000", False, "{}"], "pilihan dipakai")
    k = b.new_context(viewport={"width": 360, "height": 740}); g = k.new_page(); g.add_init_script(TIRUAN); g.goto(HAL); g.wait_for_timeout(600); sama(g.is_visible("#intro"), True, "pembuka tampil"); g.wait_for_timeout(3000); sama([g.locator("#intro").count(), g.evaluate("window.SELESAI")], [0, 1], "pembuka selesai sendiri")
    b.close()
print("GAGAL:" if galat else "Semua lolos", *galat, sep="\n"); sys.exit(bool(galat))
