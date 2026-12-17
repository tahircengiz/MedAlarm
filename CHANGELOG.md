# Sürüm Notları

Bu dosya her sürümde son kullanıcıya yönelik "Yenilikler" notlarını tutar.
Yayın iş akışı (`.github/workflows/release.yml`), bir `vX.Y.Z` etiketi gönderildiğinde
o etikete karşılık gelen bölümü otomatik olarak GitHub Release açıklamasına koyar.

> Biçim: her sürüm için `## vX.Y.Z-...` başlığı, altında madde işaretli notlar.
> Başlık, etiket adıyla birebir aynı olmalı (örn. etiket `v0.1.0-beta12` → başlık `## v0.1.0-beta12`).
> Notları sade ve kullanıcı diliyle yazın; commit/PR referansı vermeyin.

## v0.2.0-beta2
- **Yeni modern zümrüt yeşili arayüz:** Açık ferah üst başlık, günün saatine göre karşılama, içe gömülü koyu zümrüt ilerleme kartı, yuvarlatılmış kare ilaç/rutin görselleri, tek dokunuş yeşil dairesel onay (`✓` / `+`) butonları ve 4 sekmeli temiz alt gezinme çubuğu (`Ana Sayfa`, `İlaçlar`, `Geçmiş`, `Stok`) ile tüm ekranlar yenilendi.

## v0.2.0-beta1
- **Günlük rutinler & Wellness dönüşümü:** İlaçların yanında su içme, egzersiz, yürüyüş, esneme, meditasyon, uyku veya kendi özel rutinlerini ekleyebilir; ana ekranda `Tümü / İlaçlar / Rutinler` filtreleriyle takip edebilirsin.
- **Her X saatte bir & gündüz bitiş saati:** Rutin ve ilaçlar için belirli saat aralığında (örn. 09:00–21:00 arası 2 saatte bir su) otomatik hatırlatmalar oluşturabilirsin.
- **Tek kartta tekrar eden rutinler & günlük hedef sayacı:** Gün içinde birden fazla tekrar eden rutinler ana ekranda tek kartta toplanır; tamamlanan/geçen saatler soluk, gelecek saatler renkli görünür. Hedef tanımlı rutinlerde `+1 / −` hızlı sayaçla alarm dışında yaptıklarını da anında ekleyebilir, bildirimde ve akıllı saatte güncel ilerlemeyi (`4/8 bardak`) görebilirsin.
- **İlaçlarda X günlük geçici duraklatma & geçici doz değişikliği:** Ana ekrandan veya detaydan herhangi bir ilacı dilediğin gün sayısınca (1–90 gün) duraklatabilir ya da X gün boyunca geçici doz (örn. yarım tablet) tanımlayabilirsin; süre bitince otomatik normale döner.
- **Gerektiğinde (PRN) ilaç takibi:** Ağrı kesici, mide ilacı gibi sabit alarmı olmayan ilaçları tek dokunuşla kaydedebilir; son dozun ne kadar önce alındığını ve minimum bekleme süresi uyarısını görebilirsin.
- **Bugünkü dozu başka saate kaydırma:** Düzenli programı bozmadan yalnızca o günkü dozu istediğin başka bir saate taşıyabilirsin.
- **Stok gün tahmini & ilaçlar arası minimum aralık uyarısı:** Stok ekranında ve detayda kalan ilacın yaklaşık kaç gün yeteceği (~X gün / tarih) hesaplanır; birlikte alınmaması gereken ilaçlar (örn. tiroid ve demir) için erken alım uyarısı tanımlanabilir.
- **Doz & günlük sağlık notları (PDF raporuna dahil):** Her doza ve her güne kısa ölçüm/semptom notu (tansiyon, şeker, yan etki vb.) ekleyebilir; 30 günlük doktor PDF raporunda otomatik olarak görebilirsin.
- **Özel bildirim sesleri, sessiz saatler & tatil modu:** Su damlası, ilaç kutusu ve egzersiz zili sesleri eklendi; öğe bazında ses seçebilir, rutinler için sessiz saatler veya tatil modu açabilirsin (ilaç alarmları etkilenmez).
- **Ana ekran widget'ı, Soft Aura tasarımı & 30 günlük ısı haritası:** Telefon ana ekranından tek tıkla doz işaretleme widget'ı, yenilenmiş Soft Aura görünümü, karanlık mod cilası ve geçmiş ekranında 30 günlük takvim ısı haritası + uyum içgörüleri eklendi.

## v0.1.0-beta19
- **Kaydırarak gün değiştir:** Ana ekranda boş bir yerde (gün başlığında, ilaç kartlarının arasında ya da altında) parmağını sola kaydırınca sonraki güne, sağa kaydırınca önceki güne geçiyorsun. İlaç kartının üstünde kaydırmak gün değiştirmez: bekleyen dozda eskisi gibi "aldım/atla" yapar, alınmış ya da atlanmış dozda hiçbir şey yapmaz. Oklar ve "Bugüne dön" düğmesi de duruyor.

## v0.1.0-beta18
- **Başka bir güne bakarken artık "Bugün" yazmıyor:** Ana ekranda önceki ya da sonraki bir güne geçtiğinde tarihin altında "Bugün" görünüyordu ve o gün bugünmüş gibi okunuyordu. Bu aslında bugüne dönme düğmesiydi; artık takvim simgesiyle birlikte "Bugüne dön" yazıyor. Dün ve Yarın dışındaki günlerde tarih de iki kez yazılmıyor.

## v0.1.0-beta17
- **Programda olmayan fazladan dozlar temizleniyor:** Bazı ilaçlarda, asıl hatırlatma saatinin yanında yanlışlıkla oluşmuş ikinci bir doz (örneğin bir saat sonrasına kaymış bir kopya) kalabiliyordu. Bu güncellemenin ardından, ilacın programında karşılığı olmayan bu fazladan dozlar (geçmiş ve gelecek) tek seferde otomatik ayıklanıyor. Gerçek program saatlerindeki "aldım/atladım" kayıtların korunur; saat aralığıyla (her X saatte bir) kurulu ilaçlara dokunulmaz.

## v0.1.0-beta16
- **Daha sakin, daha okunur arayüz:** Ana ekran, ilaç detayı ve ayarlar yeni bir sakin teal tasarıma geçti; kutu fotoğrafın ve günün doz sırası öne çıkıyor, gereksiz renk ve vurgu azaldı. Dilersen Ayarlar'dan telefonun duvar kağıdı renklerini de açabilirsin.
- **Atlanan doz artık geri gelmiyor:** Bir dozu "atla" ya da "aldım" dediğinde kalıcı oluyor. Önceden bu dozlar bir süre sonra tekrar "bekliyor" durumuna dönüp alarmı yeniden çalabiliyordu — düzeltildi.
- **Eski tekrar eden dozlar temizleniyor:** Önceki sürümden kalan, aynı saate birden çok kez eklenmiş dozlar bu güncellemenin ardından otomatik olarak ayıklanıyor; "aldım/atladım" kayıtların korunuyor.

## v0.1.0-beta15
- **İlaç ekleme artık önce soruyor:** "İlaç ekle"ye dokununca ilacın **düzenli mi yoksa tek seferlik mi** kullanılacağını seçiyorsun.
  - Düzenli: alışılmış tam form (program, tedavi süresi, stok…).
  - Tek seferlik: yalnızca ilaç bilgisi, doz, ne zaman alınacağı (gün + saat) ve isteğe bağlı fotoğraf — sade ve hızlı.

## v0.1.0-beta14
- **Stok düzenleme** eklendi: ilaç detayında "Düzenle" ile mevcut stok miktarını doğrudan istediğin değere ayarlayabilirsin (önceden yalnızca üzerine ekleme vardı).
- **Tek seferlik / tek gün ilaç** seçeneği: tedavi süresinde "Tek gün" modunu seçip ilacın yalnızca belirli bir günde, belirlediğin saatlerde hatırlatılmasını sağlayabilirsin.
- Ayarlar → Hakkında bölümüne geliştirici ve kaynak kodu (GitHub) bağlantıları eklendi.

## v0.1.0-beta13
- Kırpma ekranındaki **onayla (✓), döndür ve iptal** düğmeleri görünmüyordu; artık üst çubukta görünüyor, böylece kırpmayı tamamlayıp ekrandan çıkabilirsin.

## v0.1.0-beta12
- İlaç fotoğrafı eklerken artık **kırpma ekranı** geliyor: kamerayla çektiğin ya da galeriden seçtiğin fotoğrafı yakınlaştırıp, kaydırıp, döndürerek sadece ilaç kutusunu çerçeveleyebilirsin.

## v0.1.0-beta11
- **Fotoğraf ekleme düzeltildi.** Kamera ve galeri seçimi görünüyordu ama fotoğraf bir türlü eklenmiyordu; artık doğru çalışıyor. Bir sorun olursa ekranda uyarı gösteriliyor.

## v0.1.0-beta10
- Kamerayla çekilen fotoğrafın bazı telefonlarda kaybolması düzeltildi.

## v0.1.0-beta9
- İlaç kutusu fotoğrafı artık ana ekrandaki doz penceresinde ve ilaç detayında görünüyor — hangi ilacı alacağın bir bakışta belli.
- Fotoğrafı görüntüleme (büyütme) ve silme seçenekleri eklendi. Fotoğraf ekranı kaplamıyor, orantılı gösteriliyor.

## v0.1.0-beta8
- **Hatırlatmalar artık akıllı saate de düşüyor.**
- Yanıtlanmayan hatırlatma, belirlenen aralıkta yeniden ses/titreşimle uyarıyor (önceden bazı telefonlarda tek sefer geliyordu).

## v0.1.0-beta7
- İlaçlara kutu fotoğrafı ekleme ve stok genel bakış ekranı eklendi.

## v0.1.0-beta6
- Daha renkli ve modern arayüz; yaşlı kullanıcılar için daha kolay kullanım.
- Doz kartlarını sağa/sola kaydırarak hızlı işlem (alındı / ertele / atla) — Ayarlar'dan değiştirilebilir.
- Büyük yazı modu.
