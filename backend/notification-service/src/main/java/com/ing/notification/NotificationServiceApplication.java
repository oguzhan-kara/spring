package com.ing.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                    NOTIFICATION SERVICE APPLICATION                           ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ RabbitMQ'dan event dinleyen ve bildirim gonderen servis.                     ║
 * ║ Email, SMS, Push notification gibi islemler yapabilir.                       ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * BU SERVISIN GOREVI
 * ==================
 *
 * 1. RabbitMQ'dan event dinle
 *    - TransferCompleted
 *    - AccountCreated
 *    - PaymentReceived
 *
 * 2. Event turune gore bildirim gonder
 *    - Email (SMTP)
 *    - SMS (Twilio, vb.)
 *    - Push notification (Firebase)
 *
 * 3. Bildirim kayitlarini sakla (opsiyonel)
 *
 * ASENKRON ISLEMIN FAYDALARI
 * ==========================
 *
 * Transaction Service email gondermek icin beklemez:
 *
 * SENKRON (kotu):
 * 1. Transfer yap (200ms)
 * 2. Email gonder (3000ms) <- BEKLE!
 * 3. Response don
 * Toplam: 3200ms
 *
 * ASENKRON (iyi):
 * 1. Transfer yap (200ms)
 * 2. Event'i RabbitMQ'ya gonder (10ms)
 * 3. Response don
 * Toplam: 210ms
 *
 * Email arkaplanda gonderilir, kullanici beklemez!
 */
@SpringBootApplication
@EnableDiscoveryClient
public class NotificationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
