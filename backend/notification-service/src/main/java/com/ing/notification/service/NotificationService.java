package com.ing.notification.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                       NOTIFICATION SERVICE                                    ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Event'leri isleyen ve bildirim gonderen servis.                              ║
 * ║                                                                              ║
 * ║ Gercek projede burada:                                                       ║
 * ║ - Email gonderimi (JavaMail, SendGrid, AWS SES)                              ║
 * ║ - SMS gonderimi (Twilio, Nexmo)                                              ║
 * ║ - Push notification (Firebase, OneSignal)                                    ║
 * ║ - In-app notification (WebSocket)                                            ║
 * ║ yapilir.                                                                     ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * EVENT-DRIVEN ARCHITECTURE (EDA) NEDIR?
 * ======================================
 *
 * Geleneksel yaklaşım (Synchronous):
 * ----------------------------------
 * TransferService -> NotificationService.sendEmail()
 *                 -> SmsService.sendSms()
 *                 -> AuditService.log()
 *
 * Problem: Her servis çağrısı için beklemek gerekir.
 *          Bir servis çökerse tüm işlem başarısız olur.
 *
 * Event-Driven yaklaşım (Asynchronous):
 * -------------------------------------
 * TransferService -> Event yayinla -> [Message Broker] -> NotificationService
 *                                                      -> SmsService
 *                                                      -> AuditService
 *
 * Avantajlar:
 * 1. Loose Coupling: Servisler birbirini doğrudan bilmez
 * 2. Scalability: Her servis bağımsız ölçeklenir
 * 3. Resilience: Bir servis çökse bile event kaybolmaz
 * 4. Flexibility: Yeni consumer eklemek kolay
 *
 * NOTIFICATION PATTERNS
 * =====================
 *
 * 1. Fire-and-Forget:
 *    - Event gönder, sonucu bekleme
 *    - En hızlı, ama garanti yok
 *
 * 2. At-least-once:
 *    - Mesaj en az bir kez işlenir
 *    - Duplicate olabilir, idempotent olmalı
 *
 * 3. Exactly-once:
 *    - Mesaj tam bir kez işlenir
 *    - En zor, transaction gerektirir
 *
 * Bu projede "at-least-once" kullanıyoruz (RabbitMQ varsayılanı).
 */
@Service
@Slf4j
public class NotificationService {

    /**
     * Transfer tamamlandığında çağrılır.
     *
     * Gönderen ve alıcı için ayrı bildirimler gönderilir.
     *
     * IDEMPOTENCY (Tekrar İşlenebilirlik)
     * ===================================
     *
     * Aynı mesaj birden fazla kez gelebilir (retry durumunda).
     * Bu yüzden işlem idempotent olmalı:
     * - Aynı transactionId ile gelen mesajı kontrol et
     * - Zaten işlenmişse tekrar işleme
     *
     * Örnek:
     * if (notificationRepository.existsByTransactionId(transactionId)) {
     *     log.info("Bu transfer için bildirim zaten gönderildi");
     *     return;
     * }
     */
    public void handleTransferCompleted(Map<String, Object> event) {
        // Event'ten verileri çıkar
        Long transactionId = ((Number) event.get("transactionId")).longValue();
        String fromAccountHolder = (String) event.get("fromAccountHolder");
        String toAccountHolder = (String) event.get("toAccountHolder");
        BigDecimal amount = new BigDecimal(event.get("amount").toString());
        String timestamp = (String) event.get("timestamp");

        log.info("═══════════════════════════════════════════════════════════════");
        log.info("                    TRANSFER BİLDİRİMİ                          ");
        log.info("═══════════════════════════════════════════════════════════════");

        /*
         * GÖNDEREN İÇİN BİLDİRİM
         * ======================
         *
         * Gerçek projede:
         * - Kullanıcının email adresini veritabanından çek
         * - Email template'i hazırla (Thymeleaf, FreeMarker)
         * - SMTP üzerinden gönder
         */
        log.info("📤 GÖNDEREN BİLDİRİMİ");
        log.info("   Kime: {}", fromAccountHolder);
        log.info("   Mesaj: Hesabınızdan {} TL transfer edildi.", amount);
        log.info("   Alıcı: {}", toAccountHolder);
        log.info("   İşlem No: {}", transactionId);
        log.info("   Tarih: {}", timestamp);

        // Simüle edilmiş email gönderimi
        sendEmail(
            fromAccountHolder,
            "Transfer Bilgilendirmesi",
            String.format("Hesabınızdan %s hesabına %s TL transfer edilmiştir.", toAccountHolder, amount)
        );

        /*
         * ALICI İÇİN BİLDİRİM
         * ===================
         */
        log.info("📥 ALICI BİLDİRİMİ");
        log.info("   Kime: {}", toAccountHolder);
        log.info("   Mesaj: Hesabınıza {} TL yatırıldı.", amount);
        log.info("   Gönderen: {}", fromAccountHolder);
        log.info("   İşlem No: {}", transactionId);
        log.info("   Tarih: {}", timestamp);

        sendEmail(
            toAccountHolder,
            "Para Transferi Alındı",
            String.format("%s hesabından hesabınıza %s TL transfer edilmiştir.", fromAccountHolder, amount)
        );

        log.info("═══════════════════════════════════════════════════════════════");
        log.info("                 BİLDİRİMLER GÖNDERİLDİ ✓                       ");
        log.info("═══════════════════════════════════════════════════════════════");
    }

    /**
     * Yeni hesap oluşturulduğunda çağrılır.
     *
     * NOTIFICATION CHANNELS (Bildirim Kanalları)
     * ==========================================
     *
     * Her kullanıcının tercih ettiği kanal farklı olabilir:
     * - Bazıları sadece email ister
     * - Bazıları SMS + email ister
     * - Bazıları push notification ister
     *
     * Bu tercihler genelde bir "NotificationPreference" tablosunda tutulur:
     *
     * CREATE TABLE notification_preferences (
     *     user_id BIGINT,
     *     channel VARCHAR(20),  -- EMAIL, SMS, PUSH, IN_APP
     *     enabled BOOLEAN,
     *     PRIMARY KEY (user_id, channel)
     * );
     */
    public void handleAccountCreated(Map<String, Object> event) {
        String accountHolder = (String) event.get("accountHolder");
        String accountNumber = (String) event.get("accountNumber");
        String accountType = (String) event.get("accountType");
        String timestamp = (String) event.get("timestamp");

        log.info("═══════════════════════════════════════════════════════════════");
        log.info("                 YENİ HESAP BİLDİRİMİ                           ");
        log.info("═══════════════════════════════════════════════════════════════");
        log.info("🎉 HOŞGELDİNİZ BİLDİRİMİ");
        log.info("   Kime: {}", accountHolder);
        log.info("   Hesap No: {}", accountNumber);
        log.info("   Hesap Türü: {}", accountType);
        log.info("   Oluşturulma: {}", timestamp);

        sendEmail(
            accountHolder,
            "ING Bankaya Hoşgeldiniz!",
            String.format("Sayın %s, %s numaralı %s hesabınız başarıyla oluşturulmuştur.",
                accountHolder, accountNumber, accountType)
        );

        // Hoşgeldin SMS'i de gönderilebilir
        sendSms(
            accountHolder,
            "ING Bankaya hoşgeldiniz! Hesabınız başarıyla oluşturuldu."
        );

        log.info("═══════════════════════════════════════════════════════════════");
    }

    /**
     * Email gönderimi (simülasyon)
     *
     * GERÇEK PROJEDE EMAIL GÖNDERİMİ
     * ==============================
     *
     * 1. Spring Mail:
     *    @Autowired
     *    private JavaMailSender mailSender;
     *
     *    SimpleMailMessage message = new SimpleMailMessage();
     *    message.setTo(recipient);
     *    message.setSubject(subject);
     *    message.setText(body);
     *    mailSender.send(message);
     *
     * 2. Template ile (HTML email):
     *    MimeMessage message = mailSender.createMimeMessage();
     *    MimeMessageHelper helper = new MimeMessageHelper(message, true);
     *    helper.setTo(recipient);
     *    helper.setSubject(subject);
     *    String htmlContent = templateEngine.process("email-template", context);
     *    helper.setText(htmlContent, true);  // true = HTML
     *    mailSender.send(message);
     *
     * 3. Async gönderim (@Async):
     *    @Async
     *    public void sendEmailAsync(String to, String subject, String body) {
     *        // Uzun süren işlem arka planda çalışır
     *        mailSender.send(message);
     *    }
     *
     * application.yml ayarları:
     * spring:
     *   mail:
     *     host: smtp.gmail.com
     *     port: 587
     *     username: your-email@gmail.com
     *     password: your-app-password
     *     properties:
     *       mail.smtp.auth: true
     *       mail.smtp.starttls.enable: true
     */
    private void sendEmail(String recipient, String subject, String body) {
        log.info("📧 EMAIL GÖNDERİLİYOR...");
        log.info("   To: {}", recipient);
        log.info("   Subject: {}", subject);
        log.info("   Body: {}", body);
        log.info("   ✓ Email gönderildi (simülasyon)");
    }

    /**
     * SMS gönderimi (simülasyon)
     *
     * GERÇEK PROJEDE SMS GÖNDERİMİ (Twilio örneği)
     * ============================================
     *
     * @Autowired
     * private TwilioRestClient twilioClient;
     *
     * public void sendSms(String phoneNumber, String message) {
     *     Message.creator(
     *         new PhoneNumber(phoneNumber),  // Alıcı
     *         new PhoneNumber("+1234567890"), // Twilio numaranız
     *         message
     *     ).create();
     * }
     *
     * application.yml:
     * twilio:
     *   account-sid: AC...
     *   auth-token: ...
     *   phone-number: +1234567890
     */
    private void sendSms(String recipient, String message) {
        log.info("📱 SMS GÖNDERİLİYOR...");
        log.info("   To: {}", recipient);
        log.info("   Message: {}", message);
        log.info("   ✓ SMS gönderildi (simülasyon)");
    }

    /**
     * Push notification gönderimi (simülasyon)
     *
     * GERÇEK PROJEDE PUSH NOTIFICATION (Firebase örneği)
     * ==================================================
     *
     * @Autowired
     * private FirebaseMessaging firebaseMessaging;
     *
     * public void sendPushNotification(String userToken, String title, String body) {
     *     Message message = Message.builder()
     *         .setToken(userToken)  // Kullanıcının cihaz token'ı
     *         .setNotification(Notification.builder()
     *             .setTitle(title)
     *             .setBody(body)
     *             .build())
     *         .build();
     *
     *     firebaseMessaging.send(message);
     * }
     *
     * Token Management:
     * - Kullanıcı uygulamayı yüklediğinde token alınır
     * - Token veritabanında saklanır
     * - Kullanıcı çıkış yapınca token silinir
     */
    @SuppressWarnings("unused")
    private void sendPushNotification(String userToken, String title, String body) {
        log.info("🔔 PUSH NOTIFICATION GÖNDERİLİYOR...");
        log.info("   Token: {}", userToken);
        log.info("   Title: {}", title);
        log.info("   Body: {}", body);
        log.info("   ✓ Push notification gönderildi (simülasyon)");
    }
}
