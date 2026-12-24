package com.example.ikapp.core.data

data class QuizQuestion(
    val id: String,
    val text: String,
    val options: List<String>
)

data class QuizPack(
    val id: String,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val questions: List<QuizQuestion>
)

/**
 * İlişki Testleri — 3 Türkçe paket × 5 soru × 4 seçenek.
 * İki taraf da testi tamamlamadan cevaplar karşı tarafa gösterilmez.
 */
object CoupleQuizzesSeed {
    val packs: List<QuizPack> = listOf(
        QuizPack(
            id = "pack_habits",
            title = "Birbirimizi Ne Kadar Tanıyoruz?",
            subtitle = "Günlük alışkanlıklar ve minik tercihler",
            emoji = "💞",
            questions = listOf(
                QuizQuestion(
                    id = "h1",
                    text = "Yoğun ve yorucu bir günün ardından en çok hangisi iyi gelir?",
                    options = listOf("Sessizce sarılmak", "Komik video izlemek", "Uzun bir telefon sohbeti", "Güzel bir kahve ve müzik")
                ),
                QuizQuestion(
                    id = "h2",
                    text = "Pazar sabahı ideal kahvaltı tercihi hangisi olurdu?",
                    options = listOf("Bol çeşit serpme", "Kruvasan ve kahve", "Evde menemen & çay", "Geç saatte brunch")
                ),
                QuizQuestion(
                    id = "h3",
                    text = "Bir film gecesinde ilk seçilecek tür hangisi?",
                    options = listOf("Romantik komedi", "Bilim kurgu / macera", "Gerilim / gizem", "Animasyon / sıcak drama")
                ),
                QuizQuestion(
                    id = "h4",
                    text = "Sürprizlerde en çok hangisi kalbini hızlandırır?",
                    options = listOf("El yazısı kısa bir mektup", "Beklenmedik çiçek / tatlı", "Birlikte planlanmış gezi", "Eski anılardan bir kolaj")
                ),
                QuizQuestion(
                    id = "h5",
                    text = "Uzak mesafede günü en güzelleştiren şey hangisi?",
                    options = listOf("Rastgele anlık fotoğraf", "Sabah/gece sesli notu", "Ortak film izlemek", "Günün sorusunu açmak")
                )
            )
        ),
        QuizPack(
            id = "pack_dreams",
            title = "Gelecek ve Hayallerimiz",
            subtitle = "Ortak planlar ve tatil hayalleri",
            emoji = "✈️",
            questions = listOf(
                QuizQuestion(
                    id = "d1",
                    text = "İlk uzun tatilimizi nereye planlasak?",
                    options = listOf("Ege / Akdeniz kıyısı", "Avrupa şehir turu", "Doğa içinde sakin kabin", "Uzak Doğu keşfi")
                ),
                QuizQuestion(
                    id = "d2",
                    text = "Aynı evde yaşarken en sevilen ortak köşe hangisi olur?",
                    options = listOf("Balkon / teras kahve köşesi", "Projektörlü film odası", "Kitaplık ve okuma koltuğu", "Müzikli geniş mutfak")
                ),
                QuizQuestion(
                    id = "d3",
                    text = "Birlikte sahipleneceğimiz evcil hayvan olsa hangisi?",
                    options = listOf("Tüylü bir kedi", "Neşeli bir köpek", "İkisi birden!", "Önce bolca bitki büyütelim")
                ),
                QuizQuestion(
                    id = "d4",
                    text = "Birlikte denememiz gereken yeni hobi hangisi?",
                    options = listOf("Seramik / resim atölyesi", "Birlikte yemek kursu", "Kamp & yıldız izleme", "Dans dersi")
                ),
                QuizQuestion(
                    id = "d5",
                    text = "Yıl dönümlerini nasıl kutlamak daha bize göre?",
                    options = listOf("Şık bir akşam yemeği", "Yeni bir şehre hafta sonu", "Evde kendi pişirdiğimiz sofra", "Zaman kapsülü açıp mektup yazmak")
                )
            )
        ),
        QuizPack(
            id = "pack_romance",
            title = "Sevgi Dili & İletişim",
            subtitle = "Birbirimize nasıl iyi geliyoruz?",
            emoji = "💌",
            questions = listOf(
                QuizQuestion(
                    id = "r1",
                    text = "Sevildiğini en yoğun hangi an hissedersin?",
                    options = listOf("Güzel ve içten sözlerde", "Bana ayrılan kaliteli zamanda", "Küçük sürpriz ve hediyelerde", "Düşünceli yardımlarda")
                ),
                QuizQuestion(
                    id = "r2",
                    text = "Küçük bir tartışmadan sonra nasıl barışmak iyi gelir?",
                    options = listOf("Biraz sakinleşip konuşmak", "Hemen sesini duyup yumuşamak", "Uzun ve dürüst bir mesaj", "Minik bir espriyle buzları eritmek")
                ),
                QuizQuestion(
                    id = "r3",
                    text = "Özlem ağır bastığında ilk yaptığın şey ne?",
                    options = listOf("Eski fotoğraf ve videolara bakmak", "Sana kalp atışı / mesaj atmak", "Ortak şarkımızı açmak", "Buluşma geri sayımına bakmak")
                ),
                QuizQuestion(
                    id = "r4",
                    text = "Buluştuğumuz ilk 5 dakikada kesin ne yaparız?",
                    options = listOf("Uzun uzun sarılıp susarız", "Heyecandan aynı anda konuşuruz", "Gülerek birbirimize bakarız", "Hemen selfie çekeriz")
                ),
                QuizQuestion(
                    id = "r5",
                    text = "İlişkimizi tek bir mevsim anlatacak olsa hangisi olurdu?",
                    options = listOf("Taze ve çiçekli ilkbahar", "Sıcak ve enerjik yaz", "Kahveli ve huzurlu sonbahar", "Battaniyeli tatlı kış")
                )
            )
        )
    )

    fun findById(packId: String): QuizPack? = packs.firstOrNull { it.id == packId }
}
