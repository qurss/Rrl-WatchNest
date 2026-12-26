# WatchNest (Android)

Arkadaşlarla gerçek zamanlı senkronize film, dizi ve video izleme uygulaması.

## GitHub'dan APK İndirme

Bu depo her `main` güncellemesinde (veya `Actions > Build WatchNest APK > Run workflow` ile manuel çalıştırıldığında) APK dosyasını otomatik olarak derler:

1. **Doğrudan APK (ZIP açmadan, önerilen):** Depodaki **Releases** sayfasına girip `latest` sürümündeki `WatchNest-v*.apk` dosyasına dokunarak indirip kurabilirsin.
2. **Alternatif:** **Actions** sekmesinde son başarılı `Build WatchNest APK` çalıştırmasına girip **Artifacts** bölümünden indirebilirsin.

## Firebase ve Google Giriş Bağlantısının Korunması

İndirilen APK'da Firebase Firestore, veritabanı kimliği ve Google ile Giriş sorunsuz çalışır çünkü:

- `app/google-services.json` ve `app/src/main/res/values/firebase_applet_config.xml` depoda eksiksiz yer alır.
- GitHub Actions her derlemede `debug.keystore.base64` dosyasını çözer ve imzalama sertifikasının **SHA-1** değerinin `app/google-services.json` içindeki `certificate_hash` ile birebir eşleştiğini doğrular (eşleşmezse bozuk APK üretmez).
- İstersen repo **Settings > Secrets and variables > Actions** altına `ANDROID_DEBUG_KEYSTORE_BASE64` secret'ı ekleyerek aynı keystore'u secret üzerinden de sağlayabilirsin.

> **Not:** Depoyu **Private (Gizli)** olarak oluşturman önerilir. İleride Google Play Store'da yayınlamak için ayrı bir release upload key oluşturup onun SHA-1 / SHA-256 değerlerini Firebase konsoluna eklemen gerekir.
