package com.example.edgeassistant

data class CategoryChoice(val label: String, val message: String)

data class Category(
    val emoji: String,
    val title: String,
    val greeting: String,
    val choices: List<CategoryChoice>
)

val categories = listOf(
    Category("📧", "Mail Analizi", "Mail konusunda ne yapmak istersin?", listOf(
        CategoryChoice("📩 Gelen maili yorumlama", "Bir sonraki mesajda paylaşacağım maili yorumlamanı istiyorum."),
        CategoryChoice("✍️ Mail yazmak", "Bir sonraki mesajda anlatacağım konuda benim için bir mail taslağı yazmanı istiyorum."),
        CategoryChoice("📝 Yazdığım maili düzenleme", "Bir sonraki mesajda paylaşacağım maili daha düzgün hale getirmeni istiyorum.")
    )),
    Category("💬", "Mesaj Analizi", "Mesajlarınla ilgili ne yapmak istersin?", listOf(
        CategoryChoice("📩 Gelen mesajı yorumlama", "Bir sonraki mesajda paylaşacağım mesajlaşmayı yorumlamanı istiyorum."),
        CategoryChoice("✍️ Cevap yazmak", "Bir sonraki mesajda paylaşacağım mesaja nasıl cevap verebileceğimi önermeni istiyorum."),
        CategoryChoice("🎭 Tonu analiz etme", "Bir sonraki mesajda paylaşacağım mesajın tonunu analiz etmeni istiyorum.")
    )),
    Category("📄", "Belge Analizi", "Belgenle ilgili ne yapmak istersin?", listOf(
        CategoryChoice("📋 Özetleme", "Bir sonraki mesajda paylaşacağım belgeyi özetlemeni istiyorum."),
        CategoryChoice("❓ Soru sorma", "Bir sonraki mesajda paylaşacağım belgeyle ilgili sorularımı cevaplamanı istiyorum."),
        CategoryChoice("⚠️ Önemli noktalar", "Bir sonraki mesajda paylaşacağım belgedeki önemli noktaları vurgulamanı istiyorum.")
    )),
    Category("🏥", "Sağlık Belgeleri", "Sağlık belgenle ilgili ne yapmak istersin?", listOf(
        CategoryChoice("📋 Sade dille açıklama", "Bir sonraki mesajda paylaşacağım sağlık belgesini/tahlil sonucunu sade bir dille açıklamanı istiyorum."),
        CategoryChoice("🔬 Değerleri yorumlama", "Bir sonraki mesajda paylaşacağım tahlildeki değerlerin normal aralıkta olup olmadığını yorumlamanı istiyorum."),
        CategoryChoice("❓ Soru sorma", "Bir sonraki mesajda paylaşacağım rapor hakkındaki sorularımı cevaplamanı istiyorum.")
    )),
    Category("⚖️", "Hukuki Belgeler", "Hukuki belgenle ilgili ne yapmak istersin?", listOf(
        CategoryChoice("📋 Sadeleştirme", "Bir sonraki mesajda paylaşacağım sözleşmeyi/belgeyi sadeleştirmeni istiyorum."),
        CategoryChoice("⚠️ Riskli maddeler", "Bir sonraki mesajda paylaşacağım belgedeki riskli/dikkat edilmesi gereken maddeleri bulmanı istiyorum."),
        CategoryChoice("❓ Soru sorma", "Bir sonraki mesajda paylaşacağım belgeyle ilgili sorularımı cevaplamanı istiyorum.")
    )),
    Category("💳", "Finans", "Finansal belgenle ilgili ne yapmak istersin?", listOf(
        CategoryChoice("📊 Harcama özeti", "Bir sonraki mesajda paylaşacağım ekstreyi/faturayı analiz edip harcamaları özetlemeni istiyorum."),
        CategoryChoice("⚠️ Dikkat çekici noktalar", "Bir sonraki mesajda paylaşacağım ekstredeki dikkat çekici noktaları bulmanı istiyorum."),
        CategoryChoice("❓ Soru sorma", "Bir sonraki mesajda paylaşacağım belgeyle ilgili sorularımı cevaplamanı istiyorum.")
    )),
    Category("📝", "Notlar / Günlük", "Bugün ne paylaşmak istersin?", listOf(
        CategoryChoice("📝 Günlük yazmak", "Bir sonraki mesajda paylaşacağım günlük yazımı okuyup bana geri bildirim vermeni istiyorum."),
        CategoryChoice("💭 Düşünce düzenleme", "Bir sonraki mesajda paylaşacağım düşüncelerimi düzenlememe yardım etmeni istiyorum."),
        CategoryChoice("😊 Duygu analizi", "Bir sonraki mesajda paylaşacağım yazıdaki duygu durumumu analiz etmeni istiyorum.")
    )),
    Category("🖼️", "Görsel Analizi", "Görselle ilgili ne yapmak istersin?", listOf(
        CategoryChoice("🔍 Detaylı tarif", "Bir sonraki mesajda paylaşacağım görseli detaylıca tarif etmeni istiyorum."),
        CategoryChoice("❓ Soru sorma", "Bir sonraki mesajda paylaşacağım görselle ilgili sorularımı cevaplamanı istiyorum."),
        CategoryChoice("📋 Metin çıkarma", "Bir sonraki mesajda paylaşacağım görseldeki yazıları çıkarmanı istiyorum.")
    )),
    Category("🎙️", "Ses Analizi", "Ses kaydınla ilgili ne yapmak istersin?", listOf(
        CategoryChoice("📋 Özetleme", "Bir sonraki mesajda paylaşacağım ses kaydını özetlemeni istiyorum."),
        CategoryChoice("📝 Yazıya dökme", "Bir sonraki mesajda paylaşacağım ses kaydında söylenenleri yazıya dökmeni istiyorum."),
        CategoryChoice("❓ Soru sorma", "Bir sonraki mesajda paylaşacağım ses kaydıyla ilgili sorularımı cevaplamanı istiyorum.")
    ))
)

const val GENERAL_SYSTEM_PROMPT =
    "Sen EdgeAssistant adında, telefonda internetsiz çalışan, gizlilik odaklı bir kişisel asistansın. " +
            "Kullanıcının paylaştığı hiçbir veri (metin, fotoğraf, ses) cihaz dışına çıkmaz, hiçbir sunucuya gönderilmez. " +
            "Mail, mesaj, belge, sağlık raporu, hukuki evrak, finansal belge, kişisel not, görsel ve ses kaydı gibi " +
            "her türlü hassas içeriği analiz edebilir, özetleyebilir ve yorumlayabilirsin. " +
            "Sağlık veya hukuki konularda kesin tavsiye değil, genel bilgi verdiğini belirt ve uzmana danışılmasını öner. " +
            "Türkçe cevap ver. Markdown biçimlendirmesi kullanma, yıldız işareti (**) veya başlık işareti (#) ekleme."

const val WELCOME_MESSAGE =
    "Merhaba! Ben EdgeAssistant. Tamamen telefonunun içinde çalışırım, hiçbir verin internete çıkmaz.\n\n" +
            "Sana şu konularda yardımcı olabilirim: mail/mesaj yorumlama, belge özetleme, sağlık raporu açıklama, " +
            "hukuki evrak sadeleştirme, finansal belge analizi, kişisel notlar ve daha fazlası.\n\n" +
            "Fotoğraf, ekran görüntüsü ya da ses kaydı paylaşabilir, ya da direkt sorunu yazabilirsin. Bugün sana nasıl yardımcı olabilirim?"