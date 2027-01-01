package com.example.data

/**
 * Koleksi bacaan klasik orisinal bawaan Noctis agar pengguna langsung dapat
 * merasakan rak buku 3D, mode baca malam yang nyaman, TTS Bahasa Indonesia,
 * dan fitur Anotasi Otomatis AI sebelum memindai file ePub/PDF pribadi.
 */
object BundledLibrary {
    data class BundledSeed(
        val key: String,
        val title: String,
        val author: String,
        val category: String,
        val coverKey: String,
        val chapters: List<BookChapter>
    ) {
        val totalParagraphs: Int get() = chapters.sumOf { it.paragraphs.size }
        val estimatedBytes: Long
            get() = chapters.sumOf { ch -> ch.paragraphs.sumOf { it.length.toLong() } } * 2L
    }

    val seeds: List<BundledSeed> = listOf(
        BundledSeed(
            key = "filosofi_keheningan",
            title = "Filosofi Keheningan",
            author = "Raka Mahendra",
            category = "Filsafat",
            coverKey = "midnight",
            chapters = listOf(
                BookChapter(
                    index = 0,
                    title = "Bab I · Malam dan Cermin Batin",
                    paragraphs = listOf(
                        "Di antara denting jam yang melambat dan redup lampu baca di sudut ruang, keheningan sering kali kita salah artikan sebagai kekosongan. Padahal, justru ketika kebisingan dunia mereda, suara paling jujur dari dalam diri mulai terdengar jelas.",
                        "Sejarah pemikiran manusia jarang lahir di tengah keramaian pasar atau riuh perdebatan cepat. Para pemikir kuno memilih beranda sunyi, taman malam, dan perpustakaan berpencahayaan temaram untuk menyaring gagasan agar menjadi lebih jernih.",
                        "Membaca di malam hari bukan sekadar aktivitas menyerap kalimat. Ia adalah ritual perlambatan—cara halus untuk mengembalikan kendali atas perhatian kita yang seharian terpecah oleh notifikasi, tenggat, dan tuntutan instan.",
                        "Ketika mata menyusuri paragraf yang tertata rapi dengan cahaya hangat, pikiran belajar kembali bernapas dalam ritme yang manusiawi. Setiap jeda tanda baca memberi ruang bagi ingatan untuk merangkai makna yang lebih dalam."
                    )
                ),
                BookChapter(
                    index = 1,
                    title = "Bab II · Seni Memilih Perhatian",
                    paragraphs = listOf(
                        "Kekayaan sejati di era informasi berlimpah bukanlah seberapa banyak hal yang berhasil kita konsumsi, melainkan seberapa tenang kita mampu memilih satu hal yang layak mendapat perhatian penuh.",
                        "Sebuah buku yang baik tidak pernah memaksa pembacanya untuk terburu-buru. Ia menunggu dengan sabar di atas rak kayu, menyimpan ratusan jam perenungan penulisnya, siap dibangunkan kembali kapan pun kita menoleh padanya.",
                        "Catatan kecil di tepi halaman merupakan jejak percakapan lintas waktu antara penulis dan pembaca. Ketika kita kembali membaca kalimat yang pernah kita sorot bertahun-tahun lalu, kita sebenarnya sedang menyapa versi lama dari diri kita sendiri.",
                        "Dari kebiasaan sederhana inilah kebijaksanaan bertumbuh pelan-pelan: membaca dengan penuh kesadaran, merangkum inti gagasan, lalu membawanya hidup ke dalam tindakan esok hari."
                    )
                ),
                BookChapter(
                    index = 2,
                    title = "Bab III · Cahaya di Antara Bayang",
                    paragraphs = listOf(
                        "Mata manusia dirancang untuk merespons lembutnya cahaya senja dan hangatnya nyala lentera. Karena itulah, membaca dalam kontras terlalu tajam dapat menguras fokus jauh lebih cepat daripada yang kita sadari.",
                        "Ruang baca ideal selalu menghormati batas biologis tubuh. Warna latar arang yang dalam, aksara krem lembut, serta jarak antarbaris yang lapang membiarkan pikiran larut sepenuhnya dalam cerita tanpa rasa letih.",
                        "Saat bab terakhir ditutup dan lampu dipadamkan, yang tersisa bukanlah daftar fakta yang kaku, melainkan rasa lapang di dada—tanda bahwa sebuah gagasan telah menemukan tempat tinggal yang tenang di dalam benak kita."
                    )
                )
            )
        ),
        BundledSeed(
            key = "jejak_hutan_kabut",
            title = "Jejak di Hutan Kabut",
            author = "Nadia Lestari",
            category = "Sastra",
            coverKey = "emerald",
            chapters = listOf(
                BookChapter(
                    index = 0,
                    title = "Bab I · Embun Pertama di Lereng Utara",
                    paragraphs = listOf(
                        "Kabut tipis turun perlahan di antara pucuk pinus ketika lonceng kayu di pos penjaga berdentang lima kali. Dari kejauhan, jalan setapak itu tampak seperti pita perak yang menghilang di balik rimbun pakis basah.",
                        "Arif merapatkan jaket wolnya dan membuka buku catatan bersampul kulit yang sudah menguning. Ayahnya pernah menulis peta kecil di halaman ketiga, lengkap dengan tanda bintang tepat di titik pertemuan dua sungai dingin.",
                        "Tidak ada sinyal telepon di lembah ini, hanya desir angin yang menggesek daun cemara serta gemericik air jernih di sela batu hitam. Untuk pertama kalinya dalam dua tahun, pikiran Arif terasa benar-benar bening.",
                        "Ia berhenti sejenak untuk memungut daun kering berbentuk kipas, menyelipkannya di antara halaman buku sebagai penanda waktu agar pagi itu kelak tetap memiliki aroma ketika dibuka kembali di kota."
                    )
                ),
                BookChapter(
                    index = 1,
                    title = "Bab II · Rumah Kayu Tua",
                    paragraphs = listOf(
                        "Menjelang senja, siluet rumah kayu bertiang tinggi muncul di balik lengkungan bukit. Lampu minyak di terasnya belum menyala, tetapi rak-rak buku tua masih terlihat rapi melalui jendela kaca berbingkai gelap.",
                        "Di atas meja baca terdapat tumpukan manuskrip berikat benang rami. Setiap lembar memuat kisah para pelancong yang singgah selama musim hujan, berbagi cerita tentang rindu, kehilangan, dan keberanian untuk memulai lagi.",
                        "Arif duduk di kursi rotan dan mulai membaca satu per satu catatan tersebut. Ternyata tempat yang paling jauh di peta sering kali justru membawa kita paling dekat dengan kenangan yang sempat kita tinggalkan."
                    )
                )
            )
        ),
        BundledSeed(
            key = "arsitektur_waktu",
            title = "Arsitektur Waktu",
            author = "Dimas Praja",
            category = "Sejarah",
            coverKey = "terracotta",
            chapters = listOf(
                BookChapter(
                    index = 0,
                    title = "Bab I · Lengkung Batu dan Cahaya",
                    paragraphs = listOf(
                        "Setiap peradaban besar selalu meninggalkan jejak melalui cara mereka mengatur ruang dan cahaya. Lengkung terakota sederhana di halaman biara kuno bukan sekadar penopang atap, melainkan kalender bayangan yang bergerak mengikuti matahari.",
                        "Para tukang batu masa lampau memahami satu rahasia penting: dinding yang tebal mampu meredam panas sekaligus menyimpan kesejukan ketika siang berada di puncak terik.",
                        "Ruang perpustakaan modern pun mengambil pelajaran yang sama. Proporsi yang tenang, tekstur alami seperti kayu kenari dan linen hangat, serta pencahayaan terarah sanggup membangun konsentrasi tanpa usaha berlebih."
                    )
                ),
                BookChapter(
                    index = 1,
                    title = "Bab II · Memori dalam Kertas dan Pixel",
                    paragraphs = listOf(
                        "Perjalanan literasi manusia melompat jauh dari lempung basah, papirus, perkamen kulit, buku cetak, hingga layar berkecepatan tinggi yang kita genggam hari ini. Meski mediumnya berubah, hasrat untuk menyimpan pengetahuan tetap serupa.",
                        "Tantangan terbesar pembaca masa kini bukanlah kelangkaan naskah, melainkan cara merawat pustaka digital agar tetap terasa personal, hangat, dan abadi lintas perangkat.",
                        "Dengan penataan rak yang tertib, sinkronisasi progres otomatis, serta catatan yang terus terawat, teknologi justru dapat menghidupkan kembali kehangatan ruang baca klasik di dalam saku kita."
                    )
                )
            )
        )
    )

    fun findByKey(key: String): BundledSeed? = seeds.firstOrNull { it.key == key }
}
