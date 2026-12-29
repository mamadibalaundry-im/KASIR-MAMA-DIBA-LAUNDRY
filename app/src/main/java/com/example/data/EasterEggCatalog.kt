package com.example.data

import java.util.Calendar
import java.util.Date
import kotlin.math.abs
import kotlin.random.Random

/**
 * Lightweight, zero-bloat deterministic catalog producing > 6,000 unique
 * Mama Diba Laundry Easter Egg messages (Humor, Motivasi, Kata Bijak, Kejutan & Doa).
 *
 * Uses index-based composition in O(1) memory so it runs effortlessly on
 * low-end Android phones without loading huge strings into RAM.
 */
object EasterEggCatalog {

    enum class Category(val label: String) {
        MOTIVASI("Motivasi"),
        HUMOR("Humor Laundry"),
        BIJAK("Kata Bijak"),
        KEJUTAN("Kejutan & Doa"),
        AYAT_QURAN("Ayat Al-Qur'an"),
        MUTIARA_ISLAM("Mutiara Islam"),
    }

    data class Message(
        val index: Int,
        val total: Int,
        val category: Category,
        val text: String,
    )

    // 45 × 36 = 1,620 Motivasi messages
    private val motivasiOpeners = listOf(
        "Semangat pagi,",
        "Hari baru dimulai,",
        "Satu langkah kecil lagi,",
        "Jangan lupa tersenyum,",
        "Percaya pada proses,",
        "Kebaikan sekecil apa pun,",
        "Kerja keras hari ini,",
        "Dengan hati yang tenang,",
        "Setiap orderan masuk,",
        "Tetap konsisten ya,",
        "Bintang lima rumahan,",
        "Mama Diba hebat,",
        "Tarik napas sejenak,",
        "Rasa lelah akan terbayar,",
        "Fokus pada kualitas,",
        "Langkah pelan tapi pasti,",
        "Awali dengan syukur,",
        "Kerja jujur dan tulus,",
        "Energi positif hari ini,",
        "Percayalah pada dirimu,",
        "Cucian boleh menumpuk,",
        "Tidak ada usaha sia-sia,",
        "Kunci sukses sederhana,",
        "Tetap hangat melayani,",
        "Raih target dengan damai,",
        "Pelanggan senang karena,",
        "Setiap lipatan rapi,",
        "Walau sibuk seharian,",
        "Rezeki sudah tertakar,",
        "Mulai dari hal sederhana,",
        "Buktikan lewat pelayanan,",
        "Disiplin kecil tiap hari,",
        "Senyum tulus di kasir,",
        "Saat hujan atau terik,",
        "Hasil terbaik lahir dari,",
        "Jadikan hari ini berarti,",
        "Tetap sabar menghadapi,",
        "Kualitas tak pernah bohong,",
        "Rencana besar dimulai dari,",
        "Selalu ada jalan bagi,",
        "Usaha rumahan bukan halangan,",
        "Semangat merawat kepercayaan,",
        "Hati ikhlas memudahkan,",
        "Ciptakan pengalaman manis,",
        "Bangga pada diri sendiri,",
    )

    private val motivasiBodies = listOf(
        "rezeki baik selalu menemukan rumah yang ramah.",
        "cucian rapi membuat hati pelanggan ikut tenang.",
        "kepercayaan pelanggan jauh lebih berharga dari sekadar untung.",
        "setiap pakaian bersih adalah bentuk cinta kecil untuk keluarga.",
        "ketelitianmu hari ini jadi alasan pelanggan kembali besok.",
        "usaha yang dirawat sepenuh hati pasti tumbuh besar.",
        "senyum sederhana bisa mencairkan hari pelanggan yang penat.",
        "tetaplah bersih, wangi, dan jujur dalam setiap timbangan.",
        "sedikit demi sedikit, bukit kebaikan terus meninggi.",
        "keberhasilan besar selalu berawal dari kebiasaan kecil.",
        "kualitas wangi yang konsisten adalah promosi paling ampuh.",
        "pelayanan tulus selalu mengalahkan iklan paling mahal.",
        "tangan yang rajin melipat sedang merapikan masa depan.",
        "jangan bandingkan langkahmu dengan orang lain, fokus saja.",
        "hari yang sibuk tanda usaha dipercaya banyak orang.",
        "doa yang tenang mengiringi setiap tetes keringatmu.",
        "ketekunan hari ini adalah ketenangan di hari esok.",
        "berikan yang terbaik bahkan saat tidak ada yang memuji.",
        "ketepatan waktu membuat nama Mama Diba makin bersinar.",
        "semoga setiap lembar kain yang rapi membawa berkah.",
        "jangan menyerah hanya karena cucian hari ini lebih berat.",
        "hati yang bersyukur membuat pekerjaan terasa lebih ringan.",
        "setiap rupiah yang halal membawa kebahagiaan berlipat.",
        "tetap ramah meski pesan WhatsApp datang bertubi-tubi.",
        "konsistensi sederhana menghasilkan reputasi luar biasa.",
        "pelanggan akan selalu mengingat siapa yang paling peduli.",
        "waktu yang kamu investasikan pasti berbuah manis.",
        "jadilah alasan mengapa tetangga merasa terbantu hari ini.",
        "tetap kuat, istirahat sebentar, lalu lanjut lagi dengan ceria.",
        "kebersihan adalah separuh dari iman dan ciri bintang lima.",
        "kerjakan satu per satu, semua pasti selesai tepat waktu.",
        "ketulusan itu terasa bahkan lewat aroma pewangi pakaian.",
        "setiap tantangan hari ini sedang mengasah kehebatanmu.",
        "pelan-pelan tapi tuntas jauh lebih baik daripada tergesa-gesa.",
        "semoga langkahmu selalu ringan dan penuh kemudahan.",
        "terima kasih sudah berjuang dengan sangat baik hari ini.",
    )

    // 45 × 36 = 1,620 Humor Laundry messages
    private val humorOpeners = listOf(
        "Fakta lucu:",
        "Misteri abad ini:",
        "Hukum alam laundry:",
        "Pengakuan jujur:",
        "Teori cucian:",
        "Kata mesin cuci:",
        "Catatan kasir:",
        "Berita hangat:",
        "Kabar dari jemuran:",
        "Tips ngakak:",
        "Pesan dari setrika:",
        "Peringatan ringan:",
        "Momen legendaris:",
        "Pantun mini:",
        "Humor tipis:",
        "Realita rumahan:",
        "Intermezzo:",
        "Ngomong-ngomong,",
        "Info penting:",
        "Teka-teki harian:",
        "Bisikan pewangi:",
        "Dialog keranjang:",
        "Sejarah singkat:",
        "Rumus rahasia:",
        "Ramalan cuaca hati:",
        "Laporan khusus:",
        "Trivia laundry:",
        "Cerita ringan:",
        "Pesan tersembunyi:",
        "Senyum dulu,",
        "Tahan tawa,",
        "Kejutan kecil:",
        "Kata keranjang cucian:",
        "Obat capek:",
        "Selingan manis:",
        "Kata hanger:",
        "Anekdot kasir:",
        "Catatan ringan:",
        "Status jemuran:",
        "Update santai:",
        "Pengingat kocak:",
        "Gosip pewangi:",
        "Edisi santai:",
        "Kata timbangan:",
        "Joke bapak-bapak:",
    )

    private val humorBodies = listOf(
        "kaus kaki itu seperti jodoh, kadang hilang satu tanpa pamit.",
        "hujan selalu turun tepat saat jemuran hampir kering sempurna.",
        "keranjang cucian kalau malam hari sepertinya bisa berkembang biak.",
        "uang receh di saku celana adalah bonus kejutan paling membahagiakan.",
        "melipat seprai karet itu ujian kesabaran tingkat nasional.",
        "baju putih dan luntur itu musuh bebuyutan sepanjang masa.",
        "kalau manusia bisa disetrika, mungkin pikiran kusut ikut rapi.",
        "aroma baju baru dicuci bisa bikin mood langsung naik seratus persen.",
        "cucian yang bilang 'sedikit kok' ternyata beratnya tujuh kilo.",
        "mesin cuci pun kadang butuh dipuji biar putarannya makin semangat.",
        "tumpukan baju bersih di kursi selalu menunggu dilipat minggu depan.",
        "noda sambal selalu memilih baju warna paling terang.",
        "kalau lagi santai matahari terik, pas jemur malah mendung romantis.",
        "setrika uap itu spa pribadi untuk kemeja yang kelelahan.",
        "pewangi lembut kadang lebih wangi daripada hati yang sedang jatuh cinta.",
        "hanger baju kalau disimpan suka saling pelukan sampai susah dipisah.",
        "satu bed cover basah terasa seperti mengangkat semangat hidup.",
        "tutup botol deterjen selalu hilang tepat saat sedang buru-buru.",
        "baju kesayangan selalu ada di paling bawah keranjang cucian.",
        "mencari ujung selotip nota kadang lebih sulit dari cari alasan.",
        "kalau dompet ikut tercuci, untung bukan hati yang ikut kusut.",
        "sepasang kaus kaki yang reuni setelah seminggu itu bikin terharu.",
        "selimut tebal paling suka bilang 'besok saja jemurnya ya'.",
        "timbangan laundry itu jujur banget, tidak pernah basa-basi.",
        "wangi bunga sakura dari pewangi bikin serasa liburan di rumah.",
        "pelanggan yang bilang 'santai aja' kadang nanya 'udah jadi belum?' sorenya.",
        "setiap kali selesai melipat, pasti muncul satu kaus lagi dari balik pintu.",
        "baju rapi bikin percaya diri naik, meski cuma ke warung sebelah.",
        "gantungan baju plastik punya bakat rahasia patah di momen tak terduga.",
        "kalau kasir tersenyum manis, itu bukan cuma ramah tapi juga ingat kopi.",
        "seragam sekolah hari Senin selalu ingat dicuci Minggu malam.",
        "cuaca boleh galau, yang penting cucian Mama Diba tetap wangi.",
        "kain yang dijemur di bawah matahari siang terasa seperti dipeluk hangat.",
        "struk rapi bikin pikiran rapi, dompet pun jadi ikut rapi.",
        "jangan lupa minum air putih, mesin cuci saja butuh air apalagi kamu.",
        "baju kusut itu wajar, yang penting senyumnya jangan ikut kusut.",
    )

    // 45 × 36 = 1,620 Kata Bijak messages
    private val bijakOpeners = listOf(
        "Renungan singkat:",
        "Pesan bijak:",
        "Pengingat hati:",
        "Filosofi hidup:",
        "Langkah bijak:",
        "Kata sederhana:",
        "Cermin hari ini:",
        "Mutiara harian:",
        "Bekal pikiran:",
        "Ilmu kehidupan:",
        "Nasehat lembut:",
        "Pelajaran kecil:",
        "Ketenangan jiwa:",
        "Kearifan lokal:",
        "Catatan batin:",
        "Sapaan bijak:",
        "Arah langkah:",
        "Prinsip hidup:",
        "Refleksi pagi:",
        "Refleksi sore:",
        "Makna usaha:",
        "Nilai sejati:",
        "Hukum kebaikan:",
        "Pesan tenang:",
        "Bisikan nurani:",
        "Kebijaksanaan:",
        "Penguat langkah:",
        "Lentera hati:",
        "Kunci damai:",
        "Rahasia berkah:",
        "Catatan emas:",
        "Suara hati:",
        "Pijakan hidup:",
        "Harmoni hari:",
        "Bekal tenang:",
        "Jendela makna:",
        "Akar kekuatan:",
        "Sari kehidupan:",
        "Pesan damai:",
        "Titik balik:",
        "Langkah sadar:",
        "Keseimbangan:",
        "Penyejuk hati:",
        "Bintang penuntun:",
        "Pesan indah:",
    )

    private val bijakBodies = listOf(
        "bukan seberapa cepat kita sampai, melainkan seberapa baik kita melangkah.",
        "kejujuran adalah fondasi paling kokoh untuk segala macam usaha.",
        "sabar bukan berarti diam, melainkan tetap bekerja dengan hati lapang.",
        "apa yang kita rawat dengan cinta akan selalu kembali membawa kebaikan.",
        "rendah hati saat ramai membuat kita selalu dicari saat sepi.",
        "berkah tidak selalu diukur dari banyaknya angka, tapi dari tenangnya rasa.",
        "menghargai waktu orang lain adalah cara terbaik menghargai diri sendiri.",
        "kesederhanaan yang rapi jauh lebih memikat daripada kemewahan yang semrawut.",
        "kita tidak bisa mengatur cuaca, tapi kita bisa menyiapkan tempat berteduh.",
        "kebaikan yang dilakukan diam-diam sering kali bergema paling panjang.",
        "setiap orang yang datang membawa cerita; layani mereka dengan empati.",
        "kedamaian hadir saat kita berhenti cemas dan mulai bersyukur.",
        "jangan remehkan pekerjaan kecil, sebab dari sanalah kepercayaan besar lahir.",
        "tangan yang memberi akan selalu merasa cukup dalam keadaan apa pun.",
        "keikhlasan membuat beban yang berat berubah menjadi pahala yang ringan.",
        "belajarlah dari air: lembut, tenang, namun mampu membersihkan banyak hal.",
        "menjaga janji tepat waktu adalah bentuk penghormatan tertinggi.",
        "kebahagiaan sejati tumbuh dari rasa cukup dan hati yang bersih.",
        "perbedaan kecil dalam ketelitian menciptakan hasil akhir yang jauh berbeda.",
        "diam sejenak saat lelah membantu kita melihat solusi lebih jernih.",
        "setiap hari adalah kesempatan baru untuk memperbaiki hal kemarin.",
        "rezeki yang tenang selalu lebih nikmat daripada yang dikejar tergesa.",
        "menolong satu keluarga hari ini berarti menabur senyum untuk esok hari.",
        "hati yang rapi memancarkan ketenangan pada siapa pun di dekatnya.",
        "konsistensi tanpa drama adalah ciri orang yang sungguh-sungguh.",
        "ucapan lembut mampu mendinginkan suasana sepanas apa pun.",
        "tidak semua hal harus selesai dalam satu menit; bernapaslah dengan tenang.",
        "kegigihan yang ditemani doa selalu lebih kuat daripada rasa ragu.",
        "menghitung syukur setiap sore membuat tidur malam lebih nyenyak.",
        "usaha yang halal adalah warisan ketenangan bagi seluruh keluarga.",
        "jadilah cahaya kecil yang tetap menyala meski ruangan sedang gelap.",
        "kesalahan adalah guru yang ramah jika kita mau mendengarkan.",
        "kualitas hidup ditentukan oleh kualitas perhatian yang kita berikan.",
        "keteraturan kecil hari ini menyelamatkan kita dari panik besok.",
        "cinta pada pekerjaan membuat hasil terlihat jauh lebih indah.",
        "sehat, cukup, dan rukun adalah kekayaan yang tak ternilai.",
    )

    // 45 × 36 = 1,620 Kejutan & Doa messages
    private val kejutanOpeners = listOf(
        "Kejutan buatmu:",
        "Doa hangat:",
        "Sapaan manis:",
        "Hadiah kata:",
        "Harapan baik:",
        "Apresiasi hari ini:",
        "Salam bintang 5:",
        "Pesan spesial:",
        "Bintang kecil:",
        "Ucapan tulus:",
        "Kirim semangat:",
        "Catatan rahasia:",
        "Sinyal bahagia:",
        "Kabar baik:",
        "Pelukan hangat:",
        "Tepuk bahu:",
        "Bonus senyum:",
        "Kartu kejutan:",
        "Doa pagi:",
        "Doa malam:",
        "Bisikan berkah:",
        "Sinar cerah:",
        "Bunga hari ini:",
        "Hadiah tenang:",
        "Rasa terima kasih:",
        "Pesan rahasia:",
        "Apresiasi tulus:",
        "Energi lembut:",
        "Harapan manis:",
        "Sapaan hangat:",
        "Kejutan kasir:",
        "Pesan cinta usaha:",
        "Doa rezeki:",
        "Doa kesehatan:",
        "Doa keluarga:",
        "Kilau hari ini:",
        "Catatan penuh harap:",
        "Bonus positif:",
        "Salam wangi:",
        "Doa tulus:",
        "Pengingat manis:",
        "Hadiah syukur:",
        "Sinar pagi:",
        "Sinar senja:",
        "Pesan istimewa:",
    )

    private val kejutanBodies = listOf(
        "semoga hari ini penuh pesanan lancar dan pelanggan yang ramah-ramah.",
        "semoga kesehatan, keselamatan, dan kebahagiaan selalu menyertai keluarga.",
        "kamu sudah melakukan pekerjaan luar biasa, pantas bangga hari ini.",
        "semoga setiap langkah di Mama Diba Laundry berbuah rezeki melimpah.",
        "semoga rezeki datang dari arah yang tidak disangka-sangka hari ini.",
        "jangan lupa istirahat cukup dan minum air hangat saat mulai capek.",
        "semoga cucian cepat kering, cuaca bersahabat, dan hati selalu lapang.",
        "terima kasih sudah menjaga kualitas layanan dengan penuh kehangatan.",
        "semoga setiap pelanggan yang datang pulang membawa senyum puas.",
        "hari ini adalah hari yang cocok untuk bersyukur atas pencapaian kecil.",
        "semoga usaha rumahan ini semakin dikenal, diberkahi, dan dicintai warga.",
        "semoga tidak ada satu pun pakaian tertukar dan semua rapi sempurna.",
        "kamu tidak sendirian; doa baik selalu mengalir menyertai usahamu.",
        "semoga keuntungan hari ini cukup untuk kebutuhan dan tabungan masa depan.",
        "semoga malam nanti tidurmu pulas dan bangun besok dengan energi baru.",
        "kejutan terbesar sering hadir tepat setelah kita sabar menanti sebentar.",
        "semoga setiap kesulitan segera berganti dengan jalan keluar yang mudah.",
        "wajah ramahmu hari ini mungkin menjadi kebaikan terbesar bagi seseorang.",
        "semoga hubungan baik dengan seluruh pelanggan terjaga sampai kapan pun.",
        "semoga saldo bertambah, pengeluaran terkendali, dan hati tetap tenang.",
        "selamat menikmati proses indah membangun bisnis dari rumah sendiri.",
        "semoga semua target minggu ini tercapai tanpa rasa terburu-buru.",
        "hadiah kecil untuk dirimu: tersenyumlah lima detik sekarang juga.",
        "semoga setiap barang belanjaan operasional awet dan selalu cukup.",
        "semoga tawa dan kehangatan tidak pernah hilang dari rumah Mama Diba.",
        "kamu layak mendapatkan apresiasi atas kerja keras yang tak selalu terlihat.",
        "semoga esok membawa kabar gembira dan kesempatan baik baru.",
        "semoga keberkahan menetap di setiap sudut ruangan laundry ini.",
        "hari ini kamu sudah cukup hebat hanya dengan tetap bertahan dan peduli.",
        "semoga langkahmu menuju impian keluarga semakin dekat setiap hari.",
        "semoga setiap pesan WhatsApp yang masuk membawa kabar manis dan lunas.",
        "semoga lelahmu diganti dengan rasa lega dan kebahagiaan yang panjang.",
        "terima kasih sudah menghadirkan layanan bintang lima dari rumah sendiri.",
        "semoga angin sejuk dan sinar matahari hari ini membawa kesegaran baru.",
        "semoga hatimu selalu damai dalam setiap angka pemasukan dan pengeluaran.",
        "semoga Allah senantiasa memudahkan segala urusan Mama Diba Laundry.",
    )

    // 32 Authentic Quranic verses (motivasi sabar, mudah setelah sulit, syukur, tawakkal, rezeki, harapan)
    private val ayatQuranList = listOf(
        "\"Maka sesungguhnya bersama kesulitan ada kemudahan. Sesungguhnya bersama kesulitan ada kemudahan.\" (QS. Al-Insyirah: 5–6)",
        "\"Allah tidak membebani seseorang melainkan sesuai dengan kesanggupannya.\" (QS. Al-Baqarah: 286)",
        "\"Hai orang-orang yang beriman, mintalah pertolongan dengan sabar dan salat. Sungguh Allah beserta orang-orang yang sabar.\" (QS. Al-Baqarah: 153)",
        "\"Barang siapa bertakwa kepada Allah, niscaya Dia akan membukakan jalan keluar baginya, dan memberinya rezeki dari arah yang tiada disangka-sangkanya.\" (QS. At-Talaq: 2–3)",
        "\"Dan barang siapa bertawakkal kepada Allah, niscaya Allah akan mencukupkan keperluannya.\" (QS. At-Talaq: 3)",
        "\"Sesungguhnya jika kamu bersyukur, niscaya Aku akan menambah nikmat kepadamu.\" (QS. Ibrahim: 7)",
        "\"Karena itu, ingatlah kamu kepada-Ku niscaya Aku ingat pula kepadamu, dan bersyukurlah kepada-Ku.\" (QS. Al-Baqarah: 152)",
        "\"Janganlah kamu berputus asa dari rahmat Allah. Sesungguhnya Allah mengampuni dosa-dosa semuanya.\" (QS. Az-Zumar: 53)",
        "\"Tuhanmu tiada meninggalkan kamu dan tiada pula benci kepadamu.\" (QS. Ad-Duha: 3)",
        "\"Dan sungguh, kelak Tuhanmu pasti memberikan karunia-Nya kepadamu sehingga engkau menjadi puas.\" (QS. Ad-Duha: 5)",
        "\"Ingatlah, hanya dengan mengingat Allah hati menjadi tenteram.\" (QS. Ar-Ra'd: 28)",
        "\"Cukuplah Allah menjadi penolong bagi kami dan Dia sebaik-baik pelindung.\" (QS. Ali 'Imran: 173)",
        "\"Janganlah kamu bersikap lemah, dan janganlah pula kamu bersedih hati, padahal kamulah orang-orang yang paling tinggi derajatnya jika kamu beriman.\" (QS. Ali 'Imran: 139)",
        "\"Janganlah engkau bersedih, sesungguhnya Allah bersama kita.\" (QS. At-Taubah: 40)",
        "\"Dan bersabarlah, karena sesungguhnya Allah tiada menyia-nyiakan pahala orang-orang yang berbuat kebaikan.\" (QS. Hud: 115)",
        "\"Boleh jadi kamu membenci sesuatu, padahal ia amat baik bagimu; dan boleh jadi kamu menyukai sesuatu, padahal ia amat buruk bagimu.\" (QS. Al-Baqarah: 216)",
        "\"Berdoalah kepada-Ku, niscaya akan Kuperkenankan bagimu.\" (QS. Ghafir: 60)",
        "\"Apabila hamba-hamba-Ku bertanya kepadamu tentang Aku, maka sesungguhnya Aku adalah dekat.\" (QS. Al-Baqarah: 186)",
        "\"Dan bahwasanya seorang manusia tiada memperoleh selain apa yang telah diusahakannya.\" (QS. An-Najm: 39)",
        "\"Maka apabila engkau telah selesai dari sesuatu urusan, tetaplah bekerja keras untuk urusan yang lain, dan hanya kepada Tuhanmulah engkau berharap.\" (QS. Al-Insyirah: 7–8)",
        "\"Sesungguhnya Allah mencintai orang-orang yang bertawakkal.\" (QS. Ali 'Imran: 159)",
        "\"Dan bersabarlah kamu, sesungguhnya janji Allah adalah benar.\" (QS. Ar-Rum: 60)",
        "\"Sesungguhnya Allah akan menolong siapa yang menolong agama-Nya.\" (QS. Al-Hajj: 40)",
        "\"Tidak ada balasan kebaikan selain kebaikan pula.\" (QS. Ar-Rahman: 60)",
        "\"Sesungguhnya orang-orang yang bersabar akan dicukupkan pahala mereka tanpa batas.\" (QS. Az-Zumar: 10)",
        "\"Dan Dialah yang menurunkan hujan sesudah mereka berputus asa dan menyebarkan rahmat-Nya.\" (QS. Asy-Syura: 28)",
        "\"Hanya kepada Engkaulah kami menyembah, dan hanya kepada Engkaulah kami meminta pertolongan.\" (QS. Al-Fatihah: 5)",
        "\"Ya Tuhan kami, berilah kami kebaikan di dunia dan kebaikan di akhirat, serta peliharalah kami dari siksa neraka.\" (QS. Al-Baqarah: 201)",
        "\"Ya Tuhanku, lapangkanlah dadaku, dan mudahkanlah untukku urusanku.\" (QS. Taha: 25–26)",
        "\"Ya Tuhanku, tambahkanlah kepadaku ilmu.\" (QS. Taha: 114)",
        "\"Wahai kaumku, bersabarlah kamu dan kuatkanlah kesabaranmu.\" (QS. Ali 'Imran: 200)",
        "\"Dan sampaikanlah kabar gembira kepada orang-orang yang sabar.\" (QS. Al-Baqarah: 155)",
    )

    // 36 Unique Islamic motivational sayings & reminders (Mutiara Islam)
    private val mutiaraIslamList = listOf(
        "Mutiara Islam: Kebersihan adalah sebagian dari iman; setiap cucian bersih yang kamu rapikan bernilai kebaikan.",
        "Mutiara Islam: Awali pekerjaan dengan Bismillah dan akhiri dengan Alhamdulillah agar lelah menjadi berkah.",
        "Mutiara Islam: Rezeki tidak pernah tertukar; ia datang tepat waktu pada hamba yang ikhtiar dan bersabar.",
        "Mutiara Islam: Senyum tulusmu di hadapan pelanggan adalah sedekah termudah yang bernilai pahala.",
        "Mutiara Islam: Allah lebih mencintai amalan yang sedikit namun terus-menerus dikerjakan dengan istiqamah.",
        "Mutiara Islam: Sebaik-baik manusia adalah yang paling banyak membawa manfaat bagi sesama.",
        "Mutiara Islam: Hati yang selalu bersyukur akan merasa cukup bahkan saat rezeki terasa sederhana.",
        "Mutiara Islam: Kejujuran dalam timbangan dan janji waktu adalah pintu terbesar keberkahan usaha.",
        "Mutiara Islam: Saat beban terasa berat, jangan lupa bahwa doa adalah senjata paling lembut sekaligus paling kuat.",
        "Mutiara Islam: Ikhtiar itu tugas kita, hasil terbaik sepenuhnya urusan Allah Yang Maha Adil.",
        "Mutiara Islam: Sabar bukan berarti menyerah, melainkan menjaga hati tetap tenang sambil terus berjuang.",
        "Mutiara Islam: Tidak ada tetes keringat yang sia-sia jika diniatkan tulus untuk menafkahi keluarga secara halal.",
        "Mutiara Islam: Tutup hari dengan istighfar dan syukur agar esok pagi langkahmu kembali ringan.",
        "Mutiara Islam: Lemah lembut dalam melayani adalah cerminan akhlak yang indah dan dirindukan pelanggan.",
        "Mutiara Islam: Rezeki yang berkah membawa ketenangan di rumah, bukan sekadar angka besar di catatan.",
        "Mutiara Islam: Jika Allah menghendaki kebaikan untukmu, tak ada satu pun yang mampu menghalanginya.",
        "Mutiara Islam: Bekerjalah seolah tidak pernah lelah menebar kebaikan, lalu serahkan sisanya kepada Allah.",
        "Mutiara Islam: Jangan iri pada rezeki orang lain; setiap rumah punya takaran dan waktunya masing-masing.",
        "Mutiara Islam: Hati yang tenang lahir dari prasangka baik kepada Allah di setiap keadaan.",
        "Mutiara Islam: Amanah menjaga barang pelanggan seperti milik sendiri adalah kunci usaha tumbuh panjang.",
        "Mutiara Islam: Ketika bingung menentukan langkah, tenang sejenak dan libatkan Allah dalam doamu.",
        "Mutiara Islam: Sedikit yang berkah jauh lebih menenangkan daripada banyak namun menghilangkan damai.",
        "Mutiara Islam: Ucapan lembut 'terima kasih' dan 'sama-sama' bisa menyejukkan hari siapa saja.",
        "Mutiara Islam: Roda kehidupan selalu berputar; hari yang mendung pasti berganti langit yang cerah.",
        "Mutiara Islam: Kekuatan sejati seorang mukmin ada pada kesabarannya saat diuji dan syukurnya saat diberi.",
        "Mutiara Islam: Jangan pernah meremehkan kebaikan sekecil apa pun, meski hanya merapikan lipatan baju.",
        "Mutiara Islam: Tawakkal yang benar selalu disertai usaha yang rapi, teliti, dan penuh tanggung jawab.",
        "Mutiara Islam: Rumah yang dipenuhi doa dan kerja halal insyaAllah selalu dinaungi ketenangan.",
        "Mutiara Islam: Ketika rezeki terasa sempit, perbanyaklah syukur, sedekah, dan istighfar.",
        "Mutiara Islam: Setiap ujian bukan untuk melemahkan, melainkan mengangkat derajat orang yang bersabar.",
        "Mutiara Islam: Jangan tergesa-gesa menyimpulkan kesulitan; boleh jadi di baliknya ada hadiah terindah dari Allah.",
        "Mutiara Islam: Niatkan setiap order yang masuk sebagai jalan memudahkan urusan keluarga lain.",
        "Mutiara Islam: Barang siapa memudahkan urusan saudaranya, insyaAllah Allah memudahkan urusannya.",
        "Mutiara Islam: Doa di sela-sela kesibukan kerja bisa menjadi penenang jiwa paling manjur.",
        "Mutiara Islam: Tetaplah rendah hati saat ramai order, dan tetap semangat saat hari terasa sepi.",
        "Mutiara Islam: Hasbunallah wa ni'mal wakil — cukuplah Allah sebagai penolong dan sebaik-baik pelindung.",
    )

    private val motivasiCount = motivasiOpeners.size * motivasiBodies.size       // 1,620
    private val humorCount = humorOpeners.size * humorBodies.size                // 1,620
    private val bijakCount = bijakOpeners.size * bijakBodies.size                // 1,620
    private val kejutanCount = kejutanOpeners.size * kejutanBodies.size          // 1,620
    private val ayatCount = ayatQuranList.size                                   // 32
    private val mutiaraCount = mutiaraIslamList.size                             // 36
    private val islamicStart = motivasiCount + humorCount + bijakCount + kejutanCount
    private val islamicTotal = ayatCount + mutiaraCount                          // 68

    val TOTAL_MESSAGES: Int = islamicStart + islamicTotal                        // 6,548

    fun getByIndex(rawIndex: Int): Message {
        val idx = ((rawIndex % TOTAL_MESSAGES) + TOTAL_MESSAGES) % TOTAL_MESSAGES
        return when {
            idx < motivasiCount -> {
                val o = idx / motivasiBodies.size
                val b = idx % motivasiBodies.size
                Message(idx + 1, TOTAL_MESSAGES, Category.MOTIVASI, "${motivasiOpeners[o]} ${motivasiBodies[b]}")
            }
            idx < motivasiCount + humorCount -> {
                val local = idx - motivasiCount
                val o = local / humorBodies.size
                val b = local % humorBodies.size
                Message(idx + 1, TOTAL_MESSAGES, Category.HUMOR, "${humorOpeners[o]} ${humorBodies[b]}")
            }
            idx < motivasiCount + humorCount + bijakCount -> {
                val local = idx - (motivasiCount + humorCount)
                val o = local / bijakBodies.size
                val b = local % bijakBodies.size
                Message(idx + 1, TOTAL_MESSAGES, Category.BIJAK, "${bijakOpeners[o]} ${bijakBodies[b]}")
            }
            idx < islamicStart -> {
                val local = idx - (motivasiCount + humorCount + bijakCount)
                val o = local / kejutanBodies.size
                val b = local % kejutanBodies.size
                Message(idx + 1, TOTAL_MESSAGES, Category.KEJUTAN, "${kejutanOpeners[o]} ${kejutanBodies[b]}")
            }
            idx < islamicStart + ayatCount -> {
                val local = idx - islamicStart
                Message(idx + 1, TOTAL_MESSAGES, Category.AYAT_QURAN, ayatQuranList[local])
            }
            else -> {
                val local = idx - (islamicStart + ayatCount)
                Message(idx + 1, TOTAL_MESSAGES, Category.MUTIARA_ISLAM, mutiaraIslamList[local])
            }
        }
    }

    fun messageForToday(now: Date = Date()): Message {
        val cal = Calendar.getInstance(BusinessRules.WIB_TIME_ZONE).apply { time = now }
        val seed = cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR)
        // Every 3rd day highlights an authentic Quranic verse or Islamic motivational quote
        return if (seed % 3 == 0) {
            getByIndex(islamicStart + abs(seed % islamicTotal))
        } else {
            val idx = abs((seed * 733) % islamicStart)
            getByIndex(idx)
        }
    }

    /**
     * Weighted random picker so authentic Ayat Al-Qur'an & Mutiara Islam appear naturally (~35%)
     * alongside the 6,480 Motivasi, Humor, Kata Bijak & Kejutan messages.
     */
    fun randomMessage(excludeIndex: Int? = null): Message {
        var idx = if (Random.nextFloat() < 0.35f) {
            islamicStart + Random.nextInt(islamicTotal)
        } else {
            Random.nextInt(islamicStart)
        }
        if (excludeIndex != null && idx + 1 == excludeIndex) {
            idx = if (idx >= islamicStart) {
                islamicStart + ((idx - islamicStart + 1) % islamicTotal)
            } else {
                (idx + 17) % islamicStart
            }
        }
        return getByIndex(idx)
    }
}
