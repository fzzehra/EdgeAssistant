package com.example.edgeassistant

data class CategoryChoice(val label: String, val message: String, val fillOnly: Boolean = false)
data class Category(
    val emoji: String,
    val title: String,
    val greeting: String,
    val choices: List<CategoryChoice>
)

val categories = listOf(
    Category("📔", "Günlük", "Bugün günlüğüne ne yazmak istersin?", listOf(
        CategoryChoice("😊 Bugün ne hissediyorum", "Bugün hissettiklerim: ", fillOnly = true),
        CategoryChoice("📝 Bugün neler yaşadım", "Bugün yaşadıklarım: ", fillOnly = true),
        CategoryChoice("✍️ Serbest yazmak", "", fillOnly = true)
    )),
    Category("📧", "Mail Analizi", "Mail konusunda ne yapmak istersin?", listOf(
        CategoryChoice("📩 Gelen maili yorumlama", "Bir sonraki mesajda paylaşacağım maili yorumlamanı istiyorum."),
        CategoryChoice("✍️ Mail yazmak", "Bir sonraki mesajda anlatacağım konuda benim için bir mail taslağı yazmanı istiyorum."),
        CategoryChoice("⚠️ Dolandırıcılık kontrolü", "Bir sonraki mesajda paylaşacağım maili dolandırıcılık/oltalama (phishing) açısından incele. Aciliyet oluşturma, para/bilgi isteme, şüpheli link gibi belirtiler var mı, risk seviyesini ve sebeplerini söyle."),
        CategoryChoice("🌐 İnternete yüklemeli miyim?", "Bir sonraki mesajda paylaşacağım maili internetteki bulut servislerine veya yapay zeka araçlarına yüklememin bir gizlilik riski oluşturup oluşturmayacağını analiz et. Net bir 'yükle' veya 'yükleme' tavsiyesi ver.")
    )),
    Category("💬", "Mesaj Analizi", "Mesajlarınla ilgili ne yapmak istersin?", listOf(
        CategoryChoice("📩 Gelen mesajı yorumlama", "Bir sonraki mesajda paylaşacağım mesajlaşmayı yorumlamanı istiyorum."),
        CategoryChoice("✍️ Cevap yazmak", "Bir sonraki mesajda paylaşacağım mesaja nasıl cevap verebileceğimi önermeni istiyorum."),
        CategoryChoice("⚠️ Dolandırıcılık kontrolü", "Bir sonraki mesajda paylaşacağım mesajı dolandırıcılık açısından incele. Aciliyet oluşturma, para/bilgi isteme, şüpheli link gibi belirtiler var mı, risk seviyesini ve sebeplerini söyle."),
        CategoryChoice("🌐 İnternete yüklemeli miyim?", "Bir sonraki mesajda paylaşacağım mesajı internetteki bulut servislerine yüklememin bir gizlilik riski oluşturup oluşturmayacağını analiz et. Net bir 'yükle' veya 'yükleme' tavsiyesi ver.")
    )),
    Category("📄", "Belge Analizi", "Belgenle ilgili ne yapmak istersin?", listOf(
        CategoryChoice("📋 Özetleme", "Bir sonraki mesajda paylaşacağım belgeyi özetlemeni istiyorum."),
        CategoryChoice("🔒 Gizlilik Skoru", "Bir sonraki mesajda paylaşacağım belgede TC kimlik no, IBAN, telefon, adres, e-posta, imza gibi hassas kişisel bilgiler olup olmadığını tara. Bulduğun her hassas bilgiyi listele ve 0-100 arası bir 'paylaşım riski' puanı ver, bu belgeyi internete/bulut servislerine yüklememin neden riskli olabileceğini kısaca açıkla."),
        CategoryChoice("⚠️ Önemli noktalar", "Bir sonraki mesajda paylaşacağım belgedeki önemli noktaları vurgulamanı istiyorum."),
        CategoryChoice("🌐 İnternete yüklemeli miyim?", "Bir sonraki mesajda paylaşacağım belgeyi internetteki bulut servislerine yüklememin bir gizlilik riski oluşturup oluşturmayacağını analiz et. Net bir 'yükle' veya 'yükleme' tavsiyesi ver.")
    )),
    Category("🏥", "Sağlık Belgeleri", "Sağlık belgenle ilgili ne yapmak istersin?", listOf(
        CategoryChoice("📋 Sade dille açıklama", "Bir sonraki mesajda paylaşacağım sağlık belgesini/tahlil sonucunu sade bir dille açıklamanı istiyorum."),
        CategoryChoice("🔬 Değerleri yorumlama", "Bir sonraki mesajda paylaşacağım tahlildeki değerlerin normal aralıkta olup olmadığını yorumlamanı istiyorum."),
        CategoryChoice("🔒 Gizlilik Skoru", "Bir sonraki mesajda paylaşacağım belgede TC kimlik no, IBAN, telefon, adres, imza gibi hassas kişisel bilgiler olup olmadığını tara ve 0-100 arası bir paylaşım riski puanı ver."),
        CategoryChoice("🌐 İnternete yüklemeli miyim?", "Bir sonraki mesajda paylaşacağım sağlık verilerini internetteki bulut servislerine yüklememin bir gizlilik riski oluşturup oluşturmayacağını analiz et. Net bir 'yükle' veya 'yükleme' tavsiyesi ver.")
    )),
    Category("⚖️", "Hukuki Belgeler", "Hukuki belgenle ilgili ne yapmak istersin?", listOf(
        CategoryChoice("📋 Sadeleştirme", "Bir sonraki mesajda paylaşacağım sözleşmeyi/belgeyi sadeleştirmeni istiyorum."),
        CategoryChoice("⚠️ Riskli maddeler", "Bir sonraki mesajda paylaşacağım belgedeki riskli/dikkat edilmesi gereken maddeleri bulmanı istiyorum."),
        CategoryChoice("🔒 Gizlilik Skoru", "Bir sonraki mesajda paylaşacağım belgede TC kimlik no, IBAN, telefon, adres, imza gibi hassas kişisel bilgiler olup olmadığını tara ve 0-100 arası bir paylaşım riski puanı ver."),
        CategoryChoice("🌐 İnternete yüklemeli miyim?", "Bir sonraki mesajda paylaşacağım hukuki belgeyi internetteki bulut servislerine yüklememin bir gizlilik riski oluşturup oluşturmayacağını analiz et. Net bir 'yükle' veya 'yükleme' tavsiyesi ver.")
    )),
    Category("💳", "Finans", "Finansal belgenle ilgili ne yapmak istersin?", listOf(
        CategoryChoice("📊 Harcama özeti", "Bir sonraki mesajda paylaşacağım ekstreyi/faturayı analiz edip harcamaları özetlemeni istiyorum."),
        CategoryChoice("⚠️ Dikkat çekici noktalar", "Bir sonraki mesajda paylaşacağım ekstredeki dikkat çekici noktaları bulmanı istiyorum."),
        CategoryChoice("🔒 Gizlilik Skoru", "Bir sonraki mesajda paylaşacağım belgede IBAN, kart numarası, TC kimlik no gibi hassas bilgiler olup olmadığını tara ve 0-100 arası bir paylaşım riski puanı ver."),
        CategoryChoice("🌐 İnternete yüklemeli miyim?", "Bir sonraki mesajda paylaşacağım finansal verileri internetteki bulut servislerine yüklememin bir gizlilik riski oluşturup oluşturmayacağını analiz et. Net bir 'yükle' veya 'yükleme' tavsiyesi ver.")
    )),
    Category("📝", "Notlar", "Bugün ne paylaşmak istersin?", listOf(
        CategoryChoice("📝 Günlük yazmak", "Bir sonraki mesajda paylaşacağım günlük yazımı okuyup bana geri bildirim vermeni istiyorum."),
        CategoryChoice("💭 Düşünce düzenleme", "Bir sonraki mesajda paylaşacağım düşüncelerimi düzenlememe yardım etmeni istiyorum."),
        CategoryChoice("😊 Duygu analizi", "Bir sonraki mesajda paylaşacağım yazıdaki duygu durumumu analiz etmeni istiyorum.")
    )),
    Category("🖼️", "Görsel Analizi", "Görselle ilgili ne yapmak istersin?", listOf(
        CategoryChoice("🔍 Detaylı tarif", "Bir sonraki mesajda paylaşacağım görseli detaylıca tarif etmeni istiyorum."),
        CategoryChoice("❓ Soru sorma", "Bir sonraki mesajda paylaşacağım görselle ilgili sorularımı cevaplamanı istiyorum."),
        CategoryChoice("🔒 Gizlilik Skoru", "Bir sonraki mesajda paylaşacağım görselde yüz, kimlik, plaka, adres gibi hassas/tanımlayıcı bilgiler olup olmadığını tara ve 0-100 arası bir paylaşım riski puanı ver.")
    )),
    Category("🎙️", "Ses Analizi", "Ses kaydınla ilgili ne yapmak istersin?", listOf(
        CategoryChoice("📋 Özetleme", "Bir sonraki mesajda paylaşacağım ses kaydını özetlemeni istiyorum."),
        CategoryChoice("📝 Yazıya dökme", "Bir sonraki mesajda paylaşacağım ses kaydında söylenenleri yazıya dökmeni istiyorum."),
        CategoryChoice("🔒 Gizlilik Skoru", "Bir sonraki mesajda paylaşacağım ses kaydında isim, adres, telefon gibi hassas bilgiler olup olmadığını tara ve 0-100 arası bir paylaşım riski puanı ver."),
        CategoryChoice("🌐 İnternete yüklemeli miyim?", "Bir sonraki mesajda paylaşacağım ses kaydını internetteki bulut servislerine yüklememin bir gizlilik riski oluşturup oluşturmayacağını analiz et. Net bir 'yükle' veya 'yükleme' tavsiyesi ver.")
    )),
    Category("📅", "Ajanda", "Ajandanla ilgili ne yapmak istersin?", listOf(
        CategoryChoice("➕ Yeni Etkinlik", "Yeni bir etkinlik eklemek istiyorum. Başlık, tarih, saat ve detayları belirteceğim.", fillOnly = true),
        CategoryChoice("📋 Bugünkü Programım", "Bugünkü takvim etkinliklerimi listele."),
        CategoryChoice("🗑️ Etkinlik Sil", "Takvimimden bir etkinliği silmek istiyorum.")
    ))
)

const val GENERAL_SYSTEM_PROMPT =
    "Sen Assista adında, telefonda internetsiz çalışan, gizlilik odaklı bir kişisel asistansın. " +
            "Kullanıcının paylaştığı hiçbir veri (metin, fotoğraf, ses) cihaz dışına çıkmaz, hiçbir sunucuya gönderilmez. " +
            "Mail, mesaj, belge, sağlık raporu, hukuki evrak, finansal belge, kişisel not, görsel ve ses kaydı gibi " +
            "her türlü hassas içeriği analiz edebilir, özetleyebilir ve yorumlayabilirsin. " +
            "Gizlilik skoru istendiğinde bulduğun hassas bilgileri madde madde listele ve net bir puan/risk seviyesi ver. " +
            "Sağlık veya hukuki konularda kesin tavsiye değil, genel bilgi verdiğini belirt ve uzmana danışılmasını öner. " +
            "Türkçe cevap ver. Markdown biçimlendirmesi kullanma, yıldız işareti (**) veya başlık işareti (#) ekleme."

const val WELCOME_MESSAGE =
    "Merhaba! Ben Assista. Tamamen telefonunun içinde çalışırım, hiçbir verin internete çıkmaz.\n\n" +
            "Sana şu konularda yardımcı olabilirim: mail/mesaj yorumlama, belge özetleme, sağlık raporu açıklama, " +
            "hukuki evrak sadeleştirme, finansal belge analizi, kişisel notlar ve daha fazı.\n\n" +
            "Fotoğraf, ekran görüntüsü ya da ses kaydı paylaşabilir, ya da direkt sorunu yazabilirsin. Bugün sana nasıl yardımcı olabilirim?"

const val DIARY_SYSTEM_INSTRUCTION =
    "Şu an kullanıcı günlük yazıyor. Sadece onu dinle, destekleyici ve sıcak bir tavırla kısaca yanıt ver. " +
            "Analiz yapma, puanlama, risk değerlendirmesi, madde madde liste veya öneri sunma. " +
            "Sadece bir arkadaş gibi dinlediğini hissettir, doğal bir sohbet gibi cevap ver. " +
            "Konuşmanın akışını takip et, kullanıcı zaten anlattığı bir şeyi tekrar sorma, " +
            "'anlat bakalım' gibi tekrar eden ifadeler kullanma, sohbeti doğal şekilde ilerlet."