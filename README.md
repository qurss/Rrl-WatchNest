# WatchNest (Android)

Arkadaşlarla gerçek zamanlı senkronize film, dizi ve video izleme uygulaması.

## GitHub'dan APK İndirme

Bu depo her `main` güncellemesinde (veya `Actions > Build WatchNest APK > Run workflow` ile manuel çalıştırıldığında) APK dosyasını otomatik olarak derler:

1. **Doğrudan APK (ZIP açmadan, önerilen):** Depodaki **Releases** sayfasına girip `latest` sürümündeki `WatchNest-v*.apk` dosyasına dokunarak indirip kurabilirsin.
2. **Alternatif:** **Actions** sekmesinde son başarılı `Build WatchNest APK` çalıştırmasına girip **Artifacts** bölümünden indirebilirsin.

## Firebase ve Google Giriş Bağlantısının Korunması

AI Studio projeyi GitHub'a gönderirken `app/google-services.json` dosyasını dışarıda bırakabilir. Bu nedenle GitHub Actions'ın bozulmadan Firebase bağlantılı APK üretebilmesi için:

1. Repo > **Settings > Secrets and variables > Actions > New repository secret** yolunu aç.
2. **Name:** `GOOGLE_SERVICES_JSON` — **Value:** AI Studio dosya gezgininden açtığın `app/google-services.json` dosyasının tam içeriği (alternatif olarak dosyayı doğrudan **Private** repodaki `app/` klasörüne yükleyebilirsin).
3. Hata günlüğünde `debug.keystore.base64 eksik` uyarısı görürsen **Name:** `ANDROID_DEBUG_KEYSTORE_BASE64` — **Value:** kök dizindeki `debug.keystore.base64` içeriğini aynı şekilde ekle.

GitHub Actions her derlemede imzalama sertifikasının **SHA-1** değerinin `app/google-services.json` içindeki `certificate_hash` ile birebir eşleştiğini doğrular (eşleşmezse bozuk APK üretmez).

> **Not:** Depoyu **Private (Gizli)** olarak tutman önerilir. İleride Google Play Store'da yayınlamak için ayrı bir release upload key oluşturup onun SHA-1 / SHA-256 değerlerini Firebase konsoluna eklemen gerekir.
