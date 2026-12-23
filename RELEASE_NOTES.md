### YounoAds v4.24 - Catatan Rilis & Pembaruan

Pembaruan fitur berlangganan lokal, optimasi performa, tipografi YouTube, serta keandalan pemutaran:

1. Fitur Ikuti / Mengikuti Channel Lokal
- Tombol Ikuti / Mengikuti: Kini tersedia di layar Player, halaman Channel, dan menu opsi video (disimpan lokal di SQLite tanpa akun Google).
- Tab Mengikuti di Home: Chip filter Mengikuti di beranda menampilkan deretan avatar channel yang diikuti untuk memfilter unggahan terbaru per channel maupun gabungan, lengkap dengan cache memori dan pembatasan request paralel.

2. Keandalan Pemutaran & Jaringan
- Upgrade NewPipeExtractor ke v0.27.2 untuk meningkatkan kompatibilitas ekstraksi stream YouTube.
- Auto-Fallback Resolusi & Recovery Stream: Pemutar otomatis mencoba resolusi alternatif yang lebih stabil jika stream awal gagal diputar, serta menyegarkan ulang URL stream yang kedaluwarsa (HTTP 403).
- Parallel Endpoint Racing: Ekstraktor cadangan Piped/Invidious kini menembak endpoint secara paralel untuk pemulihan lebih cepat, ditambah jalan pintas ke Unduhan Offline saat layar error jaringan muncul.
- Pembersihan Unduhan Terhenti: Membersihkan entri unduhan menggantung dan berkas `.tmp` sisa secara otomatis saat aplikasi dimulai.

3. Tipografi YouTube, Performa FPS, & Pembersihan Tema
- Font Gaya YouTube: Mengganti font aplikasi menjadi Roboto (`FontFamily.SansSerif`) dengan wordmark YounoAds bergaya YouTube.
- Ringkas Tema & Optimasi FPS: Menyederhanakan pilihan tema menjadi Standar dan Anime, mengisolasi recomposition pada kontrol pemutar, serta mengaktifkan high refresh rate dan baseline profile installer.
- Penyatuan `OkHttpClient` bersama (`SharedHttpClient`) dan pemecahan modul besar (`PlaybackManager`, `PlayerViewModel`, `PipedFallbackExtractor`) untuk pemeliharaan yang lebih bersih.

---

### YounoAds v4.23 - Catatan Rilis & Pembaruan

Pembaruan besar untuk tampilan ala YouTube asli, sortir video channel langsung dari server, floating miniplayer interaktif, pengelola antrean aktif, dan optimasi performa R8:

1. Tampilan Beranda, Tema Default, & Channel Ala YouTube Asli
- HomeScreen Edge-to-Edge: Thumbnail video dan playlist kini tampil penuh dari tepi ke tepi layar, lengkap dengan tombol Bookmark/Save cepat di sebelah menu titik tiga.
- Tema Default YouTube Dark Mode: Palet latar belakang utama `#0F0F0F`, permukaan `#212121`/`#272727`, serta chip kategori aktif berwarna putih bersih dengan teks gelap.
- Halaman Channel Modern: Header profil rata kiri dengan lencana verifikasi, tab garis bawah (`Videos` / `Playlists`), dan daftar video horizontal ringkas.
- Server-Side Channel Sort (`Latest` / `Popular` / `Oldest`): Mengurutkan video channel langsung melalui YouTube InnerTube API beserta pagination infinite scroll untuk memuat seluruh video pada urutan pilihan.

2. Floating Miniplayer, Transisi YouTube, & Pengelola Antrean Aktif
- Floating Miniplayer Geser Atas-Bawah: Video yang di-minimize kini mengambang di pojok kanan bawah, dapat digeser vertikal untuk mengatur posisi, digeser ke samping untuk menutup, atau diketuk untuk kembali penuh.
- Transisi Navigasi Seragam: Animasi buka halaman geser kanan-kiri, buka pemutar naik dari bawah, dan tutup pemutar menyusut ke pojok kanan bawah.
- Pengelola Antrean Aktif: Panel antrean di layar pemutar kini mendukung pengurutan naik/turun per item, penghapusan per item, dan tombol kosongkan seluruh antrean.

3. Splash Screen & Optimasi Performa
- Splash Screen Minimalis & Cepat (1 Detik): Menghilangkan kilatan layar putih (*white flash*) dengan `windowBackground` `#0F0F0F` dan memangkas jeda splash menjadi 1000ms.
- R8 Code & Resource Shrinking: Mengaktifkan `isMinifyEnabled = true` dan `isShrinkResources = true` pada build release untuk memperkecil ukuran APK dan mempercepat startup.
- Coil Image Cache Terukur: Membatasi memori cache gambar 20% RAM dan disk cache 100 MB untuk kelancaran scroll jangka panjang.

---

### YounoAds v4.22 - Catatan Rilis & Pembaruan

Pembaruan keandalan error handling, pemantauan koneksi real-time, dan pemulihan otomatis saat kembali online:

1. Pesan Error Ramah Pengguna & Keamanan Coroutines
- ErrorMessageMapper Terpusat: Menerjemahkan error teknis jaringan dan pemutar media (seperti tidak ada internet, koneksi waktu habis, error SSL, atau server sibuk) menjadi pesan bilingual yang jelas bagi pengguna.
- Keamanan Coroutines (`safeRunCatching`): Mencegah `CancellationException` tertangkap sebagai kegagalan palsu saat pengguna cepat berpindah layar atau mengganti video.
- Perbaikan Retry Mode Offline: Tombol Retry pada pemutar kini membedakan berkas lokal (`file:`) dan streaming daring agar tidak memicu error jaringan saat memutar unduhan offline.

2. Banner Status Jaringan Real-Time & Auto-Refresh
- Pemantau Koneksi (`NetworkMonitor`): Memantau status internet secara langsung menggunakan `ConnectivityManager`.
- Banner Offline & Kembali Online: Menampilkan indikator *"Tidak ada koneksi internet"* saat jaringan terputus dan konfirmasi *"Kembali terhubung ke internet"* saat pulih, tanpa menutupi pemutar video atau mode PiP.
- Auto-Refresh Saat Kembali Online: Layar beranda, pencarian, channel, playlist, dan pemutar video daring yang sedang mengalami error otomatis memuat ulang konten begitu koneksi internet kembali tersedia.

3. Observability & Global Crash Handler
- Logging Terstruktur: Menambahkan pencatatan log pada proses unduhan, muxing media, fallback streaming HTTP, pagination channel, database lokal, dan pembaruan aplikasi.
- Global Crash Handler: Mencatat stack trace dan informasi perangkat secara lokal ke `crash_logs/latest_crash.txt` apabila terjadi crash tak terduga.

---

### YounoAds v4.21 - Catatan Rilis & Pembaruan

Pembaruan besar untuk fitur usability pemutar video, keandalan penggabungan media unduhan offline, dan menu opsi video lengkap:

1. Gestur Pemutar Interaktif (Hold to 2x Speed & Swipe Down to Minimize)
- Hold to 2x Speed: Tekan dan tahan permukaan pemutar video untuk mempercepat putaran video menjadi 2.0x secara instan, lengkap dengan badge indikator "2X" dan umpan balik haptik. Melepaskan sentuhan langsung mengembalikan kecepatan ke normal.
- Swipe Down to Minimize: Geser pemutar ke bawah untuk menutup layar pemutar secara alami dengan animasi lentur (spring & dismiss threshold), kembali ke layar penjelajahan dengan mulus.

2. Peningkatan Mesin Unduhan Offline & Native Muxing
- Interleaved PTS Sample Writing: Penggabungan video MP4 dan audio AAC menggunakan MediaMuxer native Android kini berjalan secara interleaved berdasarkan waktu presentasi sampel, mencegah error buffer meluap atau timestamp out-of-order.
- Format Murni Video MP4: Opsi unduhan difokuskan pada pilihan video berkualitas tinggi (1080p, 720p, 480p, 360p, dll) dalam kontainer MP4 standar.
- Penanganan Status Gagal: Item unduhan yang gagal mendapatkan label visual "Download failed" dan dinonaktifkan dari pemutaran untuk mencegah error berkas hilang.

3. Menu Opsi Video Terpadu (Titik Tiga pada Kartu Video)
- Masuk Antrean (FIFO Queue): Tambahkan video ke antrean pemutaran langsung dari kartu video/feed. Video yang ditambahkan akan berada di antrean paling bawah dan diputar berurutan setelah video aktif selesai.
- Simpan Video Cepat: Simpan atau hapus video dari daftar Video Tersimpan secara langsung dari feed dengan notifikasi visual instan.
- Tambah ke Playlist: Kelola penambahan video ke koleksi playlist kustom atau buat playlist baru tanpa harus membuka video.
- Download Langsung: Unduh video langsung dari menu titik tiga dengan deteksi resolusi otomatis di latar belakang.
- Penyatuan Bagikan & Salin Tautan: Menggabungkan opsi bagikan dan salin link ke dalam satu antarmuka ShareBottomSheet terpadu.

---

### YounoAds v4.20 - Catatan Rilis & Pembaruan

Pembaruan durasi animasi navigasi balik Stretch Left untuk pengalaman transisi layar yang lebih halus, sinematik, dan terukur:

1. Penyetelan Durasi Animasi Stretch Left (1 Detik / 1000ms)
- Optimalisasi Timing Transisi: Menyesuaikan durasi animasi navigasi balik dari pemutar video ke beranda menjadi 1.0 detik (1000 milidetik).
- Visual Stretch Lebih Jelas: Efek penyusutan horizontal (shrink towards start) dan pergeseran ke tepi kiri (slide out to left) terlihat jauh lebih terukur, elastis, dan sinematik.
- Kontinuitas Lapisan Halus: Menyelaraskan timing fade-in layar latar belakang (900ms) dan fade-out layar pemutar (850ms) agar perpindahan layar terasa menyatu tanpa kedipan mendadak.

---

### YounoAds v4.19 - Catatan Rilis & Pembaruan

Pembaruan mesin unduhan multi-resolusi dengan penggabungan audio-video native (Hardware MediaMuxer), konfigurasi tema default Matte Black untuk instalasi baru, dan transisi animasi navigasi balik Stretch Left:

1. Unduhan Multi-Resolusi & Native Media Muxing
- Pilihan Resolusi Lengkap: Dialog unduhan kini mendeteksi seluruh resolusi video yang tersedia (1080p, 720p, 480p, 360p, 240p, 144p) serta opsi Audio Saja (M4A).
- Hardware MediaMuxer Integration: Mengunduh aliran video berkualitas tinggi dan aliran audio secara paralel, lalu menggabungkannya menjadi berkas MP4 utuh menggunakan MediaMuxer native Android tanpa aplikasi pihak ketiga.
- Notifikasi Progres Terpadu: Bilah notifikasi unduhan menampilkan tahapan terukur (0-75% unduh video, 75-95% unduh audio, 96-100% penggabungan berkas).
- Pemutaran 100% Offline Andal: Integrasi FileDataSource dan DefaultDataSource pada ExoPlayer memastikan berkas unduhan lokal dapat langsung diputar tanpa jeda loading dan tanpa memakan kuota data.

2. Tema Default Instalasi Baru (Matte Black Stealth AMOLED)
- Menetapkan tema Hitam Doff (Matte Black / Stealth AMOLED) sebagai tema bawaan standar pada saat aplikasi pertama kali dipasang di perangkat baru.
- Menjaga integritas preferensi pengguna lama saat melakukan pembaruan aplikasi tanpa mereset tema yang telah digunakan.

3. Animasi Navigasi Balik Stretch Left (Shrink to Left)
- Menggantikan animasi default kartu mengecil di tengah (scale-out 70%) saat gestur usap kembali (predictive back) dengan efek Stretch Left.
- Layar pemutar video menyusut dan bergeser secara alami ke arah kiri (shrink towards start & slide out to left), menyingkap halaman beranda di latar belakang secara mulus.

---

### YounoAds v4.18 - Catatan Rilis & Pembaruan

Pembaruan fitur Video Chapters (Segmen Bab Video) dan mesin Download Mode Offline mandiri dengan pemutaran 100% lokal tanpa koneksi internet:

1. Video Chapters (Segmen Bab Video Terintegrasi)
- Ekstraksi Otomatis: Mendeteksi segmen bab langsung dari metadata stream YouTube maupun penguraian stempel waktu (timestamps) pada deskripsi video secara akurat.
- Penanda Visual pada Garis Waktu: Garis seekbar menampilkan celah batas bab (tick marks) antar segmen video.
- Badge & Judul Bab Aktif: Saat menggeser (scrubbing), gelembung indikator menampilkan judul bab yang sedang dituju, serta judul bab yang sedang diputar tampil otomatis di bilah durasi kontrol pemutar.

2. Unduhan & Pemutaran Offline Mandiri (Offline Download Mode)
- Mesin Unduhan Latar Belakang OkHttp: Mengunduh konten video dan audio secara streaming di latar belakang dengan notifikasi progres unduhan native Android yang interaktif.
- Pilihan Kualitas Fleksibel: Dialog pemilihan unduhan mendukung Video Kualitas Tinggi (720p MP4), Video Standar (360p MP4), dan Audio Saja (M4A).
- Manajemen Berkas Scoped Storage: Berkas tersimpan rapi pada direktori Film/Musik perangkat dengan proteksi berkas sementara (.tmp) dan sanitasi nama berkas yang aman.
- Layar Media Unduhan: Halaman khusus di menu Pengaturan untuk meninjau seluruh koleksi unduhan lengkap dengan ukuran berkas, progres unduhan, dan dialog konfirmasi hapus.
- Pemutaran 100% Offline: Memutar video dan lagu unduhan langsung dari berkas lokal via ExoPlayer tanpa membutuhkan akses internet, bebas jeda buffering, dan tanpa memakan kuota data.

---

### YounoAds v4.17 - Catatan Rilis & Pembaruan

Pembaruan arsitektur transmisi jaringan dan mesin cache pemutaran video mandiri untuk pengalaman streaming tanpa jeda (Zero-Buffering Playback):

1. Resilient OkHttp Streaming Engine & Mekanisme Fallback
- Mengintegrasikan OkHttpDataSource resmi berbasis protokol HTTP/2 dengan connection pool terpadu (8 concurrent connections, keep-alive 5 menit) untuk transfer data video berkecepatan tinggi.
- Resilient Fallback Otomatis: Menyediakan mekanisme pengalihan instan ke DefaultHttpDataSource (HttpURLConnection) jika terjadi gangguan handshake TLS, pembatasan koneksi ISP, atau error transmisi jaringan tanpa memutus jalannya video.

2. Fast-Start Buffer Tuning
- Mengoptimalkan DefaultLoadControl dengan ambang batas awal (bufferForPlaybackMs) diturunkan ke 600ms dan bufferForPlaybackAfterRebufferMs ke 1200ms.
- Menjadikan video mulai memutar lebih dari 2x lebih cepat segera setelah chunk data pertama tiba di perangkat tanpa menunggu alokasi buffer berlebih.

3. Media Caching Lokal (Zero-Buffering Rewind)
- Mengimplementasikan CacheDataSource berbasis SimpleCache ExoPlayer berkapasitas 200MB dengan eviksi otomatis Least Recently Used (LRU).
- Potongan video dan audio yang sudah dimuat otomatis disimpan di penyimpanan cache lokal berkecepatan tinggi.
- Scrubbing & Rewind Instan: Pengguna dapat melompat mundur (seek back) atau memutar ulang bagian video tanpa buffering dan tanpa menggunakan kuota data internet tambahan.
- Proteksi FLAG_IGNORE_CACHE_ON_ERROR untuk memastikan integritas pemutaran tetap aman jika terjadi kendala pada penyimpanan lokal.

---

### YounoAds v4.16 - Catatan Rilis & Pembaruan

Pembaruan animasi pembuka aplikasi (Splash Screen) adaptif tema dan perombakan antarmuka seekbar pemutar video menempel rapat di bibir bawah layar ala YouTube native:

1. Splash Screen Animasi Sinematik (2.5 Detik)
- Menghadirkan layar pembuka in-app adaptif tema dengan durasi 2.5 detik (2500ms).
- Menampilkan logo ikon launcher aktif pengguna yang berpendar lembut (ambient glow) dengan animasi scale-in dan fade-in.
- Dilengkapi garis indikator pemuatan halus berbasis gradien tema dari 0% hingga 100% serta tipografi elegan JetBrains Mono.
- Pre-loading di Latar Belakang: Konten beranda (home feed) langsung mulai dimuat di latar belakang saat splash screen tampil, sehingga ketika transisi fade-out selesai, halaman utama sudah siap pakai tanpa jeda loading kosong.
- Proteksi Cold Start: Splash screen hanya berjalan saat aplikasi dibuka dari keadaan mati (cold start), dan tidak akan muncul kembali saat rotasi layar atau kembali dari background/PiP.

2. Desain Seekbar Pemutar Video Menempel Tepi Bawah (YouTube Native Style)
- Perombakan urutan tata letak kontrol bawah: baris info waktu dan tombol opsi diposisikan di atas, sedangkan seekbar diposisikan tepat di bibir paling bawah video.
- Garis seekbar membentang penuh edge-to-edge dengan clamping radius thumb scrubber agar lingkaran titik tidak terpotong di sudut layar.
- Transisi tanpa lompat: posisi garis seekbar aktif kini selaras pada baseline Y yang sama dengan progress bar minimalis saat kontrol disembunyikan.
- Penyesuaian Inset Mode Layar Penuh (Landscape): Menambahkan margin adaptif pada mode fullscreen untuk melindungi dari terpicunya gestur navigasi sistem Android dan menghindari kamera punch-hole / sudut melengkung ponsel.

---

### YounoAds v4.15 - Catatan Rilis & Pembaruan

Pembaruan fitur kustomisasi ikon aplikasi launcher mandiri dengan 10 varian estetika, integrasi pengalih komponen Android native, dan penyempurnaan dokumentasi:

1. Kustomisasi Ikon Aplikasi (App Icon Selector)
- Menghadirkan 10 pilihan ikon launcher yang dapat dipilih langsung melalui menu Pengaturan:
  - Original YounoAds: Merah marun klasik dengan aksen play bawaan.
  - Cyberpunk Neo: Latar hitam pekat dengan aksen sian elektrik dan neon magenta.
  - Sakura Pastel: Ungu plum lembut berpadu merah muda kelopak bunga sakura.
  - Stealth AMOLED: Hitam pekat obsidian murni dengan aksen merah minimalis.
  - Clean Light: Putih salju bersih dengan aksen merah cerah kontras tinggi.
  - Youno Mascot: Siluet karakter anime maskot Youno-chan.
  - Retro Pixel: Palet hijau monokrom konsol genggam retro 8-bit.
  - City Pop 80s: Indigo senja Tokyo dengan gradasi jingga keemasan.
  - Mecha Tactical: Abu-abu baja taktis dengan aksen hijau neon asam.
  - Terminal CRT: Teks hijau fosfor matriks di atas layar hitam tabung CRT.

2. Arsitektur AppIconManager Native & Reaktif
- Menggunakan mekanisme pergantian komponen Android native (PackageManager.setComponentEnabledSetting) dengan target activity alias.
- Menerapkan flag DONT_KILL_APP dan strategi aktivasi komponen target sebelum menonaktifkan komponen lama sehingga transisi berjalan mulus tanpa force close atau restart aplikasi.
- Status ikon disimpan secara persisten di penyimpanan preferensi lokal dan dipantau melalui StateFlow reaktif.

3. Pratinjau Visual & Dialog Pemilihan Modern
- Dialog pemilihan Material 3 dilengkapi kartu pratinjau visual tajam berbasis vektor drawable.
- Menampilkan nama tema ikon, ringkasan deskripsi visual, indikator centang pada ikon aktif, serta umpan balik getaran haptik saat opsi dipilih.

4. Panduan Pemasangan & Keamanan
- Penambahan panduan verifikasi Google Play Protect pada berkas dokumentasi bagi pengguna yang memasang atau memperbarui file APK mandiri dari GitHub.

---

### YounoAds v4.14 - Catatan Rilis & Pembaruan

Pembaruan besar sistem tema visual dengan penambahan kategori Dynamic System (Material You) dan Time-Adaptive (Smart Cycle), integrasi mesin deteksi waktu lokal, dan optimalisasi status visual:

1. Kategori Baru: Dynamic System (Material You Monet Engine)
- Menghadirkan 5 tema dinamis baru yang mengekstrak palet warna wallpaper perangkat pengguna secara otomatis pada Android 12+ (API 31+):
  - Dynamic Material Dark: Mode gelap Material 3 yang menyatu dengan wallpaper ponsel.
  - Dynamic AMOLED Black: Latar 100% hitam pekat hemat daya dengan aksen warna wallpaper.
  - Dynamic Material Light: Tampilan terang bersih yang selaras dengan warna perangkat.
  - Dynamic Vibrant Pulse: Kontras gelap dengan aksen warna dinamis bersaturasi tinggi.
  - Dynamic Frosted Glass: Nuansa permukaan akrilik lembut dengan sentuhan warna wallpaper.
- Dilengkapi skema warna fallback Google Material 3 Baseline yang aman untuk perangkat Android di bawah versi 12.

2. Kategori Baru: Time-Adaptive / Smart Cycle (Siklus Waktu Pintar)
- Memperkenalkan 5 tema siklus waktu otomatis yang berevolusi sepanjang hari berdasarkan jam nyata:
  - Siklus Karakter Youno-chan: Sakura Lo-Fi pagi hari, Matcha Zen siang hari, City Pop senja, Cyberpunk Neo-Tokyo malam hari, dan Ocean Abyss tengah malam.
  - Siklus Sirkadian Ramah Mata: Putih Bersih pagi hari, Kontras Tinggi siang hari, Sepia Malam senja, Hitam Doff malam hari, dan AMOLED Merah Redup tengah malam.
  - Siklus Panorama Alam & Musim: Fuyu Yuki fajar salju, Matcha Zen siang, Momiji Autumn senja maple, Sumi-e Ink malam, dan Ocean Abyss larut malam.
  - Siklus Estetika Digital Retro: Retro Pixel Game Boy siang hari, Vaporwave senja 90-an, Dracula Developer malam hari, dan Terminal Hacker CRT tengah malam.
  - Siklus Dinamis Siang & Malam: Dynamic Light siang hari, Dynamic Frosted senja, Dynamic Dark malam hari, dan Dynamic AMOLED tengah malam.

3. Arsitektur SmartTimeEngine Reaktif & Hemat Daya
- Mesin waktu cerdas mendeteksi 5 fase waktu lokal (Pagi, Siang, Senja, Malam, dan Larut Malam) menggunakan siaran OS Android native (ACTION_TIME_TICK) tanpa proses background polling yang menguras baterai.
- Tema aktif dan warna antarmuka bertransisi tepat waktu saat jam berganti.

4. Status Kosong Adaptif Tema (Theme-Adaptive Empty State)
- Menampilkan ilustrasi karakter anime pada tema kategori Anime dan tema siklus berkarakter.
- Menampilkan ikon vektor bertema yang minimalis, rapi, dan bersih pada tema non-anime.

5. Peningkatan UI Dialog Pemilihan Tema
- Baris tab kategori tema kini mendukung scroll horizontal mulus sehingga seluruh kategori (Standar, Anime, Dinamis, Siklus Waktu, Khusus) tertata rapi tanpa terpotong.
- Penambahan badge khusus "Siklus" dan indikator 3 titik warna representasi pergantian waktu pada tema siklus.
