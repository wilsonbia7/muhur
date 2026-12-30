# Mühür

Seçtiğin uygulamaları, telefonunun kendi parmak izi ve PIN'iyle kilitleyen sade bir Android uygulaması.
*A plain Android app that locks the apps you choose with your phone's own fingerprint and PIN. [English](#english)*

![Mühür ekranları: ana sayfa, ayarlar, kilit saatleri, kilit](docs/ekranlar.png)

**[APK'yı indir (1.2.2) / Download the APK](https://github.com/wilsonbia7/muhur/raw/main/apk/Muhur-1.2.2.apk)**

## Özellikler
- Telefonunda kayıtlı parmak izi, PIN, desen veya parola kullanılır; yeni şifre yok.
- Yeniden kilitleme: hemen, 30 saniye, 1 dakika, 5 dakika sonra veya ekran kapanınca.
- Kilit saatleri: istersen yalnızca seçtiğin gün ve saatlerde kilitler.
- Açma denemeleri: açılmadan çıkılan kilitler ve eşleşmeyen parmak izleri.
- Ayarlar kilidi; erişilebilirlik ve uygulama kaldırma ekranlarını da kapsar.
- Açık ve koyu tema, Türkçe ve İngilizce.

## Gizlilik
- **İnternet izni yok.** Uygulama hiçbir yere veri gönderemez.
- PIN'in ve parmak izin uygulamaya ulaşmaz; doğrulamayı Android yapar ve yalnızca sonucu bildirir.
- **Erişilebilirlik izni istemez.** Hangi uygulamanın açıldığını Android'in kullanım kaydından öğrenir, ekranını okuyamaz ve bu kaydı saklamaz.
- Kilitli uygulama listesi ve açma denemeleri telefonda kalır, yedeklere girmez.

## Kurulum (Samsung)
1. Ayarlar > Güvenlik ve gizlilik > **Otomatik Engelleyici**'yi kapat, APK'yı kur, sonra yeniden aç.
2. Mühür'ü aç ve adımları izle.
3. İzin açılmıyorsa: Uygulama bilgileri > ⋮ > **Kısıtlanmış ayarlara izin ver**.
4. Ana sayfadaki **Koruma kapanmasın** satırına dokunup izin ver.

Android 11 ve üzeri gerekir.

## Sınırlar
Mühür bir kilittir, şifreleme değildir. Telefonunu açık halde eline alan meraklı birini durdurur. Şunlara karşı koruma sağlamaz:
- Hızlı panelin "etkin uygulamalar" listesinden Mühür'ün durdurulması (koruma en geç yaklaşık 15 dakika içinde kendini yeniden başlatmayı dener)
- Kilit saatleri kullanılıyorsa telefonun saatinin değiştirilmesi
- Yanlış PIN denemelerinin kaydı; Android bunu uygulamalara bildirmez
- Güvenli mod, ADB veya geliştirici araçları
- Bildirimlerde ve son uygulamalar ekranında görünen içerik
- Açılır pencere (pop-up) görünümü; kilit bu görünümde henüz denenmedi

Daha güçlü ayrım için Samsung Güvenli Klasör'ü kullan.

## Derleme
JDK 21 ve Android SDK ile: `./gradlew assembleDebug testDebugUnitTest`

## English
Mühür ("seal") asks for your phone's own fingerprint or screen lock before a chosen app opens. It has **no internet permission**, never sees your PIN or fingerprint, and needs no accessibility permission: Android's usage log tells it which app was opened. Optional lock hours and a record of failed attempts are kept on the phone only. It is a lock, not encryption: it does not protect against stopping it from the active apps list, safe mode, ADB, notification content or the preview in recent apps. Requires Android 11+.

## Lisans / License
[GPL-3.0](LICENSE). Simgeler / Icons: [Lucide](https://lucide.dev), [ISC ve MIT](app/src/main/assets/licenses/lucide.txt).
