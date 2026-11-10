# -*- coding: utf-8 -*-
"""Generate Tutorial Install.pdf for Xentrix."""
from pathlib import Path

from fpdf import FPDF

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "Tutorial Install.pdf"
FONT_REG = r"C:\Windows\Fonts\arial.ttf"
FONT_BOLD = r"C:\Windows\Fonts\arialbd.ttf"


class TutorialPDF(FPDF):
    def __init__(self):
        super().__init__(format="A4", unit="mm")
        self.set_auto_page_break(auto=True, margin=18)
        self.add_font("Body", "", FONT_REG)
        self.add_font("Body", "B", FONT_BOLD)
        self.set_margins(18, 16, 18)

    def header(self):
        if self.page_no() == 1:
            return
        self.set_font("Body", "", 8)
        self.set_text_color(110, 110, 110)
        self.cell(0, 6, "Xentrix - Leasing Motor  |  Tutorial Install", ln=True)
        self.set_draw_color(200, 200, 200)
        self.line(18, 14, 192, 14)
        self.ln(4)
        self.set_text_color(30, 30, 30)

    def footer(self):
        self.set_y(-14)
        self.set_font("Body", "", 8)
        self.set_text_color(120, 120, 120)
        self.cell(0, 8, f"Halaman {self.page_no()}/{{nb}}", align="C")

    def h1(self, text):
        self.set_font("Body", "B", 14)
        self.set_text_color(20, 55, 95)
        self.ln(2)
        self.multi_cell(0, 8, text)
        self.set_draw_color(20, 55, 95)
        self.line(18, self.get_y(), 80, self.get_y())
        self.ln(4)
        self.set_text_color(30, 30, 30)

    def h2(self, text):
        self.set_font("Body", "B", 11)
        self.set_text_color(35, 35, 35)
        self.ln(1)
        self.multi_cell(0, 7, text)
        self.ln(1)
        self.set_text_color(30, 30, 30)

    def p(self, text):
        self.set_font("Body", "", 10)
        self.multi_cell(0, 5.5, text)
        self.ln(1.5)

    def bullet(self, text, indent=6):
        x = self.l_margin + indent
        self.set_x(x)
        self.set_font("Body", "", 10)
        bullet_w = 5
        self.cell(bullet_w, 5.5, chr(8226))
        self.multi_cell(0, 5.5, text)
        self.ln(0.8)

    def numbered(self, num, text):
        self.set_font("Body", "B", 10)
        label = f"{num}."
        self.cell(8, 5.5, label)
        self.set_font("Body", "", 10)
        self.multi_cell(0, 5.5, text)
        self.ln(1.2)

    def callout(self, title, body):
        self.ln(1)
        start_y = self.get_y()
        width = 174
        inner = width - 6
        # Measure content height without drawing
        self.set_font("Body", "B", 10)
        h_title = len(self.multi_cell(inner, 5.5, title, dry_run=True, output="LINES")) * 5.5
        self.set_font("Body", "", 10)
        h_body = len(self.multi_cell(inner, 5.5, body, dry_run=True, output="LINES")) * 5.5
        h = h_title + h_body + 6
        if start_y + h > self.page_break_trigger:
            self.add_page()
            start_y = self.get_y()
        self.set_fill_color(255, 248, 230)
        self.set_draw_color(220, 170, 60)
        self.rect(self.l_margin, start_y, width, h, style="DF")
        self.set_xy(self.l_margin + 3, start_y + 2)
        self.set_font("Body", "B", 10)
        self.set_text_color(120, 80, 10)
        self.multi_cell(inner, 5.5, title)
        self.set_x(self.l_margin + 3)
        self.set_font("Body", "", 10)
        self.set_text_color(50, 40, 20)
        self.multi_cell(inner, 5.5, body)
        self.set_text_color(30, 30, 30)
        self.set_y(start_y + h + 2)
        self.ln(2)

    def table_2col(self, rows, col1=55, col2=119):
        self.set_font("Body", "B", 9)
        self.set_fill_color(20, 55, 95)
        self.set_text_color(255, 255, 255)
        self.cell(col1, 7, rows[0][0], border=1, fill=True)
        self.cell(col2, 7, rows[0][1], border=1, fill=True, ln=True)
        self.set_text_color(30, 30, 30)
        self.set_font("Body", "", 9)
        fill = False
        for left, right in rows[1:]:
            if fill:
                self.set_fill_color(242, 246, 250)
            else:
                self.set_fill_color(255, 255, 255)
            x = self.get_x()
            y = self.get_y()
            # measure heights
            self.set_xy(x + col1, y)
            # use multi_cell for right then left with same row height
            # simpler: single-line cells with wrapping via multi_cell manual
            self.set_xy(x, y)
            # compute needed height
            lines_l = self.multi_cell(col1, 5, left, border=0, dry_run=True, output="LINES")
            self.set_xy(x + col1, y)
            lines_r = self.multi_cell(col2, 5, right, border=0, dry_run=True, output="LINES")
            h = max(len(lines_l), len(lines_r)) * 5 + 2
            if self.get_y() + h > self.page_break_trigger:
                self.add_page()
                y = self.get_y()
                x = self.l_margin
            self.set_xy(x, y)
            self.rect(x, y, col1, h, style="DF" if fill else "D")
            self.rect(x + col1, y, col2, h, style="DF" if fill else "D")
            self.set_xy(x + 1.5, y + 1)
            self.multi_cell(col1 - 3, 5, left)
            self.set_xy(x + col1 + 1.5, y + 1)
            self.multi_cell(col2 - 3, 5, right)
            self.set_xy(x, y + h)
            fill = not fill
        self.ln(3)


def build():
    pdf = TutorialPDF()
    pdf.alias_nb_pages()
    pdf.add_page()

    # Cover block
    pdf.ln(18)
    pdf.set_font("Body", "B", 22)
    pdf.set_text_color(20, 55, 95)
    pdf.multi_cell(0, 10, "Xentrix - Leasing Motor", align="C")
    pdf.ln(2)
    pdf.set_font("Body", "B", 16)
    pdf.set_text_color(60, 60, 60)
    pdf.multi_cell(0, 8, "Tutorial Install", align="C")
    pdf.ln(4)
    pdf.set_draw_color(20, 55, 95)
    pdf.line(70, pdf.get_y(), 140, pdf.get_y())
    pdf.ln(8)
    pdf.set_font("Body", "", 11)
    pdf.set_text_color(50, 50, 50)
    pdf.multi_cell(
        0,
        6,
        "Panduan singkat memasang dan menjalankan aplikasi di PC server "
        "sampai halaman login terbuka di browser, serta cara membuka dari PC client.",
        align="C",
    )
    pdf.ln(10)

    # 1. Ringkasan
    pdf.h1("1. Ringkasan")
    pdf.p(
        "Xentrix dijalankan di satu PC server. PC lain (client) hanya membuka alamat "
        "server lewat browser. Tidak perlu memasang Docker atau WSL di PC client."
    )
    pdf.bullet(
        "PC server: sekali Xentrix-init.bat (pasang WSL/Docker + build). "
        "Sehari-hari klik ikon Xentrix di Desktop."
    )
    pdf.bullet("PC client: browser saja.")

    # 2. Persyaratan
    pdf.h1("2. Persyaratan Minimum")
    pdf.h2("2.1 PC Server")
    pdf.table_2col(
        [
            ("Item", "Minimum"),
            (
                "Sistem operasi",
                "64-bit. Windows 10 22H2 (build 19045) Pro, Enterprise, atau Education yang sudah update, "
                "atau Windows 11. Windows 10 Home, 32-bit, dan ARM tidak dijamin atau tidak didukung.",
            ),
            ("Prosesor", "CPU 64-bit dengan virtualisasi (Intel VT-x / AMD-V) aktif di BIOS."),
            ("Memori (RAM)", "8 GB (disarankan 16 GB agar lebih nyaman)."),
            ("Ruang disk", "Sekitar 20–30 GB kosong (WSL, Docker, image, dan data aplikasi)."),
            (
                "Hak akses",
                "Administrator hanya untuk Xentrix-init.bat. "
                "Ikon Xentrix di Desktop tidak perlu Administrator.",
            ),
            (
                "Lokasi folder",
                "Salin seluruh folder aplikasi ke C:\\Xentrix. Jangan taruh folder aplikasi di Desktop atau OneDrive. "
                "Yang di Desktop hanya ikon Xentrix (shortcut).",
            ),
            ("Jaringan", "PC server menyala; firewall mengizinkan akses HTTP (port 80 atau 8080)."),
        ]
    )

    pdf.h2("2.2 PC Client")
    pdf.table_2col(
        [
            ("Item", "Minimum"),
            ("Sistem operasi", "Windows 32-bit atau 64-bit."),
            ("Browser", "Browser modern (Chrome / Edge). Cukup selama bisa membuka halaman web."),
            ("Docker / WSL", "Tidak diperlukan."),
            ("Jaringan", "Terhubung ke jaringan yang sama dengan PC server (LAN)."),
            ("Alamat akses", "http://IP-PC-server/  (atau http://IP-PC-server:8080/ jika port 80 dipakai)."),
        ]
    )
    pdf.p(
        "Installer Chrome offline 32-bit tersedia di folder installers "
        "(googlechromestandaloneenterprise32.msi) untuk PC client yang belum punya browser."
    )

    # 3. Persiapan
    pdf.h1("3. Persiapan File")
    pdf.p("Di dalam folder Xentrix terdapat subfolder installers. Idealnya berisi:")
    pdf.bullet("wsl.3.0.3.0.x64.msi — pemasang WSL (untuk PC server).")
    pdf.bullet("Docker Desktop Installer.exe — pemasang Docker Desktop (untuk PC server).")
    pdf.bullet(
        "googlechromestandaloneenterprise32.msi — opsional, untuk PC client 32-bit tanpa browser."
    )
    pdf.p(
        "Xentrix-init.bat mengunduh pemasang WSL dan Docker hanya jika file itu belum ada di folder installers. "
        "Untuk PC tanpa internet saat pasang, salin kedua file itu ke folder installers sebelum menjalankan Xentrix-init.bat. "
        "Build pertama tetap butuh internet untuk image Docker (PostgreSQL, Java, Node, nginx) meskipun MSI sudah lokal. "
        "Ikon Xentrix di Desktop tidak mengunduh apa pun."
    )

    # 4. Menjalankan server
    pdf.h1("4. Menjalankan di PC Server")
    pdf.numbered(1, "Salin SELURUH folder Xentrix ke C:\\Xentrix. Jangan taruh folder aplikasi di Desktop atau OneDrive.")
    pdf.numbered(2, "Klik dua kali Xentrix-init.bat.")
    pdf.numbered(3, "Izinkan permintaan Administrator (UAC).")
    pdf.numbered(
        4,
        "Tunggu proses memasang WSL, Docker Desktop, lalu build aplikasi. "
        "Build pertama butuh internet untuk image dan bisa memakan waktu cukup lama.",
    )
    pdf.numbered(
        5,
        "Jika Windows meminta restart: restart PC, login kembali, lalu klik Xentrix-init.bat lagi.",
    )
    pdf.numbered(
        6,
        "Setelah berhasil, browser terbuka ke localhost (http://localhost/ atau "
        "http://localhost:8080/ jika port 80 sudah terpakai) dan ikon Xentrix dibuat "
        "di Desktop orang yang memasang (Xentrix.bat tetap di folder aplikasi).",
    )
    pdf.numbered(
        7,
        "Login awal: pengguna admin, kata sandi Admin@123. Segera ganti kata sandi dari dalam aplikasi.",
    )
    pdf.numbered(
        8,
        "Hari-hari berikutnya: klik ikon Xentrix di Desktop. Tanpa Administrator dan tanpa internet.",
    )

    pdf.callout(
        "Penting bila proses terasa macet (stuck)",
        "Jika jendela hitam Command Prompt / PowerShell terasa diam lama: klik jendela itu, lalu tekan Enter. "
        "Jika jendela biru/putih Docker Desktop terbuka dan tampak menunggu: klik Skip agar Docker dapat lanjut, "
        "lalu tunggu sampai status Docker menjadi Running.",
    )

    # 5. Client
    pdf.h1("5. Membuka dari PC Client")
    pdf.numbered(
        1,
        "Pastikan PC server sudah menjalankan Xentrix dan Docker Desktop berstatus Running.",
    )
    pdf.numbered(
        2,
        "Di PC client, buka browser lalu ketik alamat server, contoh: http://192.168.1.10/ "
        "(ganti dengan IP PC server yang sebenarnya).",
    )
    pdf.numbered(
        3,
        "Jika halaman tidak terbuka di port default, coba http://IP-PC-server:8080/.",
    )

    pdf.h2("5.1 Jika PC client belum punya browser")
    pdf.p(
        "Pasang Chrome dari file offline di folder installers "
        "(googlechromestandaloneenterprise32.msi) dengan cara biasa: klik dua kali file MSI, "
        "ikuti langkah pemasang, selesai. Jika browser modern sudah terpasang, langkah ini tidak perlu."
    )

    # 6. Operasional
    pdf.h1("6. Catatan Operasional")
    pdf.bullet("Sehari-hari klik ikon Xentrix di Desktop. Tanpa Administrator dan tanpa unduhan.")
    pdf.bullet("Xentrix-init.bat hanya untuk pasang pertama dan pembaruan versi.")
    pdf.bullet(
        "Jika ikon Xentrix di Desktop hilang: jalankan Xentrix-init.bat sekali. "
        "Jika versi itu sudah terpasang, init membuat ulang ikon Desktop lalu meminta Anda mengkliknya. "
        "Aplikasi tidak dinyalakan otomatis pada kasus itu. Cadangan: Xentrix.bat di folder aplikasi."
    )
    pdf.bullet("Jangan taruh folder aplikasi di Desktop atau OneDrive. Yang di Desktop hanya ikon Xentrix.")
    pdf.bullet("Jangan Sign out dari Windows di PC server. Kunci layar dengan Win+L.")
    pdf.bullet("Biarkan Docker Desktop tetap Running agar aplikasi tetap bisa diakses.")
    pdf.bullet("Saat pasang, Xentrix-init.bat menonaktifkan sleep dan hibernate saat listrik AC.")
    pdf.bullet(
        "Setelah mati listrik, biasanya Docker dan container nyala sendiri. "
        "Jika aplikasi tidak terbuka, klik ikon Xentrix di Desktop."
    )

    # 7. Ringkas troubleshooting
    pdf.h1("7. Jika Ada Kendala")
    pdf.table_2col(
        [
            ("Gejala", "Yang bisa dicoba"),
            ("Minta restart berulang", "Restart, login, klik Xentrix-init.bat lagi sampai selesai."),
            ("Proses diam / stuck", "Klik jendela hitam Command Prompt / PowerShell lalu tekan Enter; jika jendela Docker biru/putih terbuka, klik Skip."),
            ("Docker belum Running (saat pasang)", "Buka Docker Desktop, tunggu Running, lalu klik Xentrix-init.bat lagi."),
            ("Aplikasi tidak terbuka setelah PC nyala", "Klik ikon Xentrix di Desktop."),
            ("Ikon Desktop akses ditolak atau Docker gagal", "Keluar lalu masuk Windows sekali, lalu klik ikon Xentrix di Desktop."),
            ("Virtualisasi error", "Nyalakan Intel VT-x / AMD-V di BIOS, simpan, boot ulang."),
            ("Windows 32-bit (server)", "Tidak didukung. Gunakan PC server 64-bit."),
            ("Client tidak bisa akses", "Cek IP server, kabel/Wi-Fi, firewall, dan coba port 8080."),
            ("Port 80 terpakai", "Aplikasi otomatis memakai port 8080. Akses lewat :8080."),
            (
                "Pembaruan versi tidak terpasang",
                "Setelah menyalin folder baru, klik Xentrix-init.bat, bukan launcher Desktop.",
            ),
        ]
    )

    pdf.ln(4)
    pdf.set_font("Body", "", 9)
    pdf.set_text_color(100, 100, 100)
    pdf.multi_cell(
        0,
        5,
        "Dokumen ini mencakup langkah hingga aplikasi terbuka di browser (localhost / IP server). "
        "Panduan fitur harian aplikasi disediakan terpisah bila diperlukan.",
        align="C",
    )

    # 8. Note Mode Trial (halaman akhir)
    pdf.add_page()
    pdf.h1("8. Note Mode Trial")
    pdf.p(
        "Aplikasi Xentrix - Leasing Motor dapat dipakai dalam Mode Trial sebelum lisensi penuh diaktifkan. "
        "Ketentuan berikut berlaku untuk semua pengguna."
    )

    pdf.h2("8.1 Durasi Trial")
    pdf.p("Mode Trial berakhir bila salah satu batas berikut tercapai lebih dulu:")
    pdf.bullet(
        "Maksimal 7 kali Tutup Hari (EOD) yang berhasil, atau"
    )
    pdf.bullet(
        "Maksimal 3 hari kalender sejak login pertama berhasil."
    )
    pdf.p(
        "Manakah yang tercapai lebih dulu akan mengunci aplikasi. "
        "Setelah terkunci, Anda perlu memasukkan kode lisensi untuk membuka kembali."
    )

    pdf.h2("8.2 Ketentuan selama Trial")
    pdf.bullet(
        "Semua menu tetap dapat digunakan selama Mode Trial, kecuali Backup & Restore "
        "(Backup Database, Restore Database, Backup Uploads, dan Restore Uploads) "
        "yang tidak tersedia dalam mode trial."
    )
    pdf.bullet(
        "Saat trial berakhir dan aplikasi terkunci: data bisnis dan pengguna tetap ada. "
        "Anda diarahkan ke halaman login. Login dengan kata sandi tidak tersedia sampai "
        "lisensi dibuka. Masukkan kode lisensi pada form yang tersedia."
    )
    pdf.bullet(
        "Saat lisensi berhasil dibuka untuk pertama kali: data transaksi direset ke keadaan "
        "awal (tanggal sistem kembali ke hari ini, master seperti COA tetap). Akun Security "
        "Administrator dibuat ulang (pengguna admin, kata sandi Admin@123)."
    )
    pdf.bullet(
        "Memasang ulang aplikasi tanpa menghapus data database (volume DB) "
        "tidak mengembalikan Mode Trial jika aplikasi sudah terkunci."
    )

    pdf.callout(
        "Penting",
        "Simpan kode lisensi yang Anda terima dari penyedia. Setelah terkunci, "
        "hanya kode lisensi yang dapat membuka aplikasi kembali. "
        "Setelah unlock, segera ganti kata sandi admin default.",
    )

    pdf.output(str(OUT))
    print(f"Wrote {OUT}")


if __name__ == "__main__":
    build()
