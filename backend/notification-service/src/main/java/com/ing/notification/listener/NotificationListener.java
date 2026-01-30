package com.ing.notification.listener;

import com.ing.notification.config.RabbitMQConfig;
import com.ing.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                       RABBITMQ LISTENER                                       ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ RabbitMQ queue'sunu dinleyen ve mesajlari isleme alan component.             ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * @RabbitListener NASIL CALISIR?
 * ==============================
 *
 * 1. Spring, bu annotation'i gorur
 * 2. Belirtilen queue'yu dinlemeye baslar
 * 3. Mesaj gelince metodu cagir
 * 4. Mesaji parametre olarak gecir
 *
 * MESAJ TIPLERI
 * =============
 *
 * Parametre tipi olarak kullanilabilir:
 * - String: Ham mesaj (text)
 * - byte[]: Binary mesaj
 * - Message: Spring AMQP Message nesnesi (header'lar dahil)
 * - Custom DTO: JSON mesaj otomatik deserialize edilir
 * - Map<String, Object>: JSON'i map olarak al
 *
 * ACKNOWLEDGEMENT (ACK) MODLARI
 * =============================
 *
 * Mesajin basariyla islediiginin RabbitMQ'ya bildirilmesi.
 *
 * 1. AUTO (varsayilan)
 *    - Metod basaryla biterse ACK
 *    - Exception firlatilirsa NACK (mesaj tekrar denenir)
 *
 * 2. MANUAL
 *    - Kod icinde acikca channel.basicAck() cagir
 *    - Daha fazla kontrol ama daha karmasik
 *
 * 3. NONE
 *    - ACK yok, mesaj hemen silinir
 *    - Tehlikeli! Mesaj kaybolabilir
 *
 * CONCURRENCY (Esazamanlilik)
 * ===========================
 *
 * Ayni anda kac mesaj isleneecegini ayarla:
 *
 * @RabbitListener(queues = "...", concurrency = "3-10")
 * - Minimum 3, maximum 10 consumer thread
 * - Yuk arttikca thread sayisi artar
 *
 * ERROR HANDLING
 * ==============
 *
 * Mesaj islenirken hata olursa:
 * 1. Exception firlatilir
 * 2. Mesaj NACK edilir
 * 3. Mesaj queue'nun basina veya DLQ'ya (Dead Letter Queue) gider
 * 4. Retry mekanizmasi devreye girer
 *
 * DLQ (Dead Letter Queue):
 * Islenemeyen mesajlarin gittigi ozel queue.
 * Manuel inceleme veya sonradan islenme icin.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationListener {

    private final NotificationService notificationService;

    /**
     * RabbitMQ'dan gelen mesajlari dinle ve isle
     *
     * @RabbitListener parametreleri:
     * - queues: Dinlenecek queue adi/adlari
     * - concurrency: Esazamanli consumer sayisi
     * - errorHandler: Hata durumunda cagrilacak handler
     */
    @RabbitListener(queues = RabbitMQConfig.NOTIFICATION_QUEUE)
    public void handleNotification(Map<String, Object> event) {
        /*
         * EVENT STRUCTURE
         * ===============
         * {
         *   "eventType": "TRANSFER_COMPLETED",
         *   "transactionId": 1,
         *   "fromAccountId": 1,
         *   "fromAccountHolder": "Ahmet Yilmaz",
         *   "toAccountId": 2,
         *   "toAccountHolder": "Mehmet Demir",
         *   "amount": 500.00,
         *   "timestamp": "2024-01-15T10:30:00"
         * }
         */

        String eventType = (String) event.get("eventType");
        log.info("Event alindi: type={}, data={}", eventType, event);

        try {
            // Event turune gore islem yap
            switch (eventType) {
                case "TRANSFER_COMPLETED":
                    notificationService.handleTransferCompleted(event);
                    break;

                case "ACCOUNT_CREATED":
                    notificationService.handleAccountCreated(event);
                    break;

                default:
                    log.warn("Bilinmeyen event turu: {}", eventType);
            }

            log.info("Event basariyla islendi: {}", eventType);

        } catch (Exception e) {
            /*
             * HATA YONETIMI
             * =============
             *
             * Exception firlatilirsa:
             * 1. Mesaj NACK edilir
             * 2. Mesaj queue'ya geri doner
             * 3. Tekrar denenr
             *
             * Sonsuz dongu onlemek icin:
             * - Retry limit koy
             * - Dead Letter Queue kullan
             * - Exponential backoff uygula
             */
            log.error("Event islenirken hata: {}", e.getMessage(), e);
            throw e;  // Mesajin tekrar denenmesi icin exception firlat
        }
    }
}
