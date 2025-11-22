# FloatBox ICS – Android Ice Cream Sandwich (4.0.x) için Hafif Sistem Yardımcısı

FloatBox ICS, yalnızca Android Ice Cream Sandwich (4.0.x) cihazlar için geliştirilmiş, hafif ve tamamen native olarak derlenen bir sistem yardımcı uygulamasıdır. Proje, günümüzde destek dışı kalan eski cihazlarda modern ve hızlı erişim özellikleri sağlayarak kullanım deneyimini iyileştirmek amacıyla tasarlanmıştır. Uygulama Flutter arayüzünden türetilmiş yapıyı korumakla birlikte, derleme artık tam native Gradle süreci üzerinden yapılmaktadır.

Proje, kişisel kullanım senaryosu için – özellikle Galaxy Trend (Android 4.0.4) üzerinde – cihazı günlük kullanımda daha işlevsel hale getirmek amacıyla geliştirilmiştir. 2025 yılında ICS için uygulama geliştirmek büyük ölçüde terk edilmiş bir alan olduğundan, FloatBox ICS modern araçların eski Android API’lerinde çalışması için özel çözümlemeler içermektedir.

## Özellikler

*   Floating overlay (yüzen balon) arayüzünü başlatma/durdurma
*   Balon rengini özelleştirme
*   Wi-Fi, Bluetooth, ekran döndürme, mobil veri ve Rahatsız Etme modunu açma/kapatma
*   Kamera, telefon, mesajlar, ayarlar ve Google uygulamalarına hızlı erişim
*   Medya oynatıcı için oynat/duraklat kontrolü

## Teknik Detaylar ve Geliştirme Notları

*   Android 4.0.x API’leri ile uyumlu çalışan özelleştirilmiş overlay servisi.
*   Flutter projelerindeki standart `flutter build/run` süreci yerine tamamen native Gradle üzerinden derleme (`./gradlew assembleRelease`).
*   Düşük bellekli cihazlarda stabilite için hafif servis mimarisi.
*   Eski cihazlarda izin yönetimi, pencere türleri (`SYSTEM_ALERT_WINDOW`) ve API uyumluluğu için manuel optimizasyonlar.
*   2025 yılında ICS için modern proje altyapısı oluşturmak adına özel çözümlemeler.

## Derleme

Projeyi derlemek için terminalde aşağıdaki komutu çalıştırın:

```bash
./gradlew assembleRelease
```