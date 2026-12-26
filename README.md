# WatchNest (Android)

Arkadaşlarla gerçek zamanlı senkronize film, dizi ve video izleme uygulaması.

## Quick Share ve WhatsApp ile Paylaşım

1. **Uygulama içinden:** **Profil** ekranındaki **Uygulamayı Paylaş** kartından doğrudan **APK Paylaş** (Quick Share, Bluetooth, Telegram) veya **ZIP Paylaş** (`.apk` engelleyen WhatsApp vb. uygulamalar) butonlarına basabilirsin.
2. **GitHub Releases'ten:** Her başarılı derlemede **Releases > `latest`** altında hem `WatchNest-v*.apk` hem de `WatchNest-v*.zip` bulunur.

## Firebase ve Google Giriş Bağlantısının Korunması

AI Studio projeyi GitHub'a gönderirken `app/google-services.json` ve `debug.keystore.base64` dosyalarını dışarıda bırakır. GitHub Actions'ta bozulmadan APK derlemek için **1 kez** şu iki GitHub Secret'ı ekle:

1. Repo > **Settings > Secrets and variables > Actions > New repository secret**
2. **`GOOGLE_SERVICES_JSON`** → Firebase Console'dan (`gen-lang-client-0522186370` > Project Settings > `com.aistudio.watchnest.kqvrmx`) indirdiğin `google-services.json` dosyasının içeriği.
3. **`ANDROID_DEBUG_KEYSTORE_BASE64`** → `debug.keystore.base64` dosyasının içeriği.

> **Sadece telefondan anahtar oluşturma:** `debug.keystore.base64` dosyasına ulaşamıyorsan GitHub **Actions > Generate Signing Key (One-Time) > Run workflow** çalıştır. Günlükte çıkan **SHA-1** ve **SHA-256** değerlerini Firebase Console'a ekleyip güncel `google-services.json`'ı indir, ardından artifact'teki `debug.keystore.base64` içeriğini `ANDROID_DEBUG_KEYSTORE_BASE64` secret'ı olarak kaydet.

Her derlemede imzalama sertifikasının **SHA-1** değeri `app/google-services.json` ile doğrulanır; eşleşmezse bozuk APK üretilmez.

> **Not:** Depoyu **Private (Gizli)** olarak tutman önerilir.
