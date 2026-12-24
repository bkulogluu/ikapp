package com.example.ikapp.core.data

data class SeedQuestion(
    val id: String,
    val category: String,
    val text: String
)

/**
 * Günlük soru havuzu — ilk 60+ Türkçe soru.
 * Backend bağlandığında `daily_questions` tablosundan gelecektir.
 */
object DailyQuestionsSeed {
    val questions = listOf(
        SeedQuestion("q01", "Tanışma", "İlk tanıştığımız gün beni en çok neyin şaşırttı?"),
        SeedQuestion("q02", "Derin Bağ", "Yanımda olmadığın bir günde beni en çok hangi an özletiyor?"),
        SeedQuestion("q03", "Eğlenceli", "Şu an sihirli bir kapı olsa birlikte hangi şehre ışınlanırdık?"),
        SeedQuestion("q04", "Günlük", "Bende seni en çok güldüren minik alışkanlığım nedir?"),
        SeedQuestion("q05", "Gelecek", "Bir yıl sonraki kendimize tek bir not bırakacak olsan ne yazardın?"),
        SeedQuestion("q06", "Tanışma", "Bana dair ilk dikkatini çeken detay hangisiydi?"),
        SeedQuestion("q07", "Derin Bağ", "Sence ilişkimizin en güçlü süper gücü ne?"),
        SeedQuestion("q08", "Eğlenceli", "İkimizin hayatını bir film yapsalar türü ve adı ne olurdu?"),
        SeedQuestion("q09", "Günlük", "Bugün benim için yapabileceğin en minik tatlı şey ne olurdu?"),
        SeedQuestion("q10", "Gelecek", "Birlikte yaşlanınca hangi rutinimizi asla bırakmamalıyız?"),
        SeedQuestion("q11", "Derin Bağ", "Seni gerçekten anladığımı en çok ne zaman hissettin?"),
        SeedQuestion("q12", "Eğlenceli", "Aynı anda sadece tek bir tatlıyı sonsuza kadar yiyebilsek hangisini seçerdik?"),
        SeedQuestion("q13", "Günlük", "Beni düşündüğünde aklına gelen ilk şarkı hangisi?"),
        SeedQuestion("q14", "Gelecek", "Bir sonraki buluşmamızda ilk yapacağımız şey ne olsun?"),
        SeedQuestion("q15", "Tanışma", "İlk mesajlaşmalarımızdan hâlâ unutmadığın bir cümle var mı?"),
        SeedQuestion("q16", "Derin Bağ", "Uzak mesafede sana en çok iyi gelen mesaj türü hangisi?"),
        SeedQuestion("q17", "Eğlenceli", "Hangi konuda ikimiz de gereksiz rekabetçiyiz?"),
        SeedQuestion("q18", "Günlük", "Şu an birlikte olsak tam olarak ne yapıyor olurduk?"),
        SeedQuestion("q19", "Gelecek", "Birlikte mutlaka görmek istediğimiz üç ülke hangileri?"),
        SeedQuestion("q20", "Derin Bağ", "Sana göre benim en sıcak sevgi dilim hangisi?"),
        SeedQuestion("q21", "Eğlenceli", "Çocukluk fotoğraflarımdan en komik bulduğun hangisi olurdu?"),
        SeedQuestion("q22", "Günlük", "Son günlerde beni düşünerek gülümsediğin bir anı anlat."),
        SeedQuestion("q23", "Gelecek", "Evimizde mutlaka olmasını istediğin bir köşe nasıl olurdu?"),
        SeedQuestion("q24", "Tanışma", "Birlikte geçirdiğimiz en unutulmaz akşam hangisiydi?"),
        SeedQuestion("q25", "Derin Bağ", "Zor bir günümde benden duymak isteyeceğin destek cümlesi ne?"),
        SeedQuestion("q26", "Eğlenceli", "Bir günlüğüne yer değiştirsek benim günümde ilk neyi yapardın?"),
        SeedQuestion("q27", "Günlük", "Bugün seni en çok mutlu eden küçük detay neydi?"),
        SeedQuestion("q28", "Gelecek", "Birlikte denemek istediğin yeni bir hobi var mı?"),
        SeedQuestion("q29", "Derin Bağ", "Bende en çok hayran olduğun karakter özelliği nedir?"),
        SeedQuestion("q30", "Eğlenceli", "Issız bir adaya düşsek yanıma alacağım 3 şeyden biri ne olurdu?"),
        SeedQuestion("q31", "Günlük", "Uyandığında ilk aklına gelen düşünce genellikle ne oluyor?"),
        SeedQuestion("q32", "Gelecek", "Birlikte yapacağımız en çılgın hafta sonu kaçamağı nasıl olurdu?"),
        SeedQuestion("q33", "Tanışma", "Bana karşı ilk kez kelebekler hissettiğin anı hatırlıyor musun?"),
        SeedQuestion("q34", "Derin Bağ", "İkimizin arasında sadece bizim anladığımız bir espri hangisi?"),
        SeedQuestion("q35", "Eğlenceli", "Hangi dizideki çift bize en çok benziyor?"),
        SeedQuestion("q36", "Günlük", "Akşam görüntülü konuşmada yapmaktan en çok keyif aldığın şey ne?"),
        SeedQuestion("q37", "Gelecek", "İlk yıl dönümümüzde nasıl bir anı biriktirmek istersin?"),
        SeedQuestion("q38", "Derin Bağ", "Sesimi duyduğunda kendini en çok nasıl hissediyorsun?"),
        SeedQuestion("q39", "Eğlenceli", "İkimizin ortak bir kahve dükkanı olsa adını ne koyardık?"),
        SeedQuestion("q40", "Günlük", "Bana şu an bir iltifat etme hakkın olsa ne söylerdin?"),
        SeedQuestion("q41", "Gelecek", "Bir sonraki doğum günümde bana nasıl bir sürpriz yapmayı hayal edersin?"),
        SeedQuestion("q42", "Tanışma", "İlk buluşmamızda üzerimde olan hangi detayı hatırlıyorsun?"),
        SeedQuestion("q43", "Derin Bağ", "Sana göre güveni en çok ne büyütür?"),
        SeedQuestion("q44", "Eğlenceli", "Hangi yemeği benim elimden yemeyi çok istiyorsun?"),
        SeedQuestion("q45", "Günlük", "Bu hafta bana en çok hangi konuda teşekkür etmek istersin?"),
        SeedQuestion("q46", "Gelecek", "Birlikte izleyeceğimiz bir film maratonunun teması ne olurdu?"),
        SeedQuestion("q47", "Derin Bağ", "Beni özlediğinde yaptığın küçük bir alışkanlık var mı?"),
        SeedQuestion("q48", "Eğlenceli", "Karaokede birlikte söylesek salonu yıkacağımız şarkı hangisi?"),
        SeedQuestion("q49", "Günlük", "Ruh halini şu an bir hava durumuyla anlatsan ne olurdu?"),
        SeedQuestion("q50", "Gelecek", "İlerde çocuğumuz ya da evcil hayvanımız olsa ne isim verirdik?"),
        SeedQuestion("q51", "Tanışma", "İlk kez vedalaşmak zorunda kaldığımız anı nasıl hatırlıyorsun?"),
        SeedQuestion("q52", "Derin Bağ", "Birbirimize verdiğimiz en güzel söz sence hangisi?"),
        SeedQuestion("q53", "Eğlenceli", "Bende en sevimli bulduğun 'kusur' hangisi?"),
        SeedQuestion("q54", "Günlük", "Bu akşam birlikte yürüyüş yapabilsek nereye giderdik?"),
        SeedQuestion("q55", "Gelecek", "Bir gün aynı şehirde yaşarken ilk pazar sabahımız nasıl geçerdi?"),
        SeedQuestion("q56", "Derin Bağ", "Sana hangi rengin veya mevsimin beni hatırlattığını düşünüyorsun?"),
        SeedQuestion("q57", "Eğlenceli", "Zaman makinesiyle bir anımıza geri dönebilsek hangisini seçerdin?"),
        SeedQuestion("q58", "Günlük", "Bugün benim için bir dilek tutma şansın olsa ne dilerdin?"),
        SeedQuestion("q59", "Gelecek", "Birlikte öğreneceğimiz ilk yabancı kelime veya yemek hangisi olsun?"),
        SeedQuestion("q60", "Derin Bağ", "İkimizi üç kelimeyle özetlemen gerekse hangi kelimeleri seçerdin?")
    )

    fun questionForDateKey(dateKey: String): SeedQuestion {
        val hash = kotlin.math.abs(dateKey.hashCode())
        return questions[hash % questions.size]
    }
}
