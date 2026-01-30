package com.ing.transaction.service;

import com.ing.transaction.config.KafkaConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                       KAFKA PRODUCER SERVICE                                  ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Kafka'ya event gondermek icin kullanilan servis.                             ║
 * ║                                                                              ║
 * ║ Bu servis, transaction event'lerini Kafka'ya publish eder.                  ║
 * ║ Event'ler kalici olarak saklanir ve analiz icin kullanilabilir.             ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * KAFKA vs RABBITMQ - BU PROJEDE
 * ==============================
 *
 * ┌─────────────────────────────────────────────────────────────────────────────┐
 * │                                                                              │
 * │  Transaction Service                                                         │
 * │       │                                                                      │
 * │       ├──────────► RabbitMQ ──────────► Notification Service                │
 * │       │            (Bildirim)           - Email gonder                       │
 * │       │            - Teslim et          - SMS gonder                         │
 * │       │            - Is bitti, sil      - Push notification                  │
 * │       │                                                                      │
 * │       └──────────► Kafka ─────────────► Analytics Service                   │
 * │                    (Event Log)          - Transaction analizi               │
 * │                    - Kalici sakla       - Fraud detection                   │
 * │                    - Replay mumkun      - Raporlama                         │
 * │                    - Audit trail        - Machine learning                  │
 * │                                                                              │
 * └─────────────────────────────────────────────────────────────────────────────┘
 *
 * NEDEN IKISI DE?
 * ===============
 *
 * 1. RabbitMQ - "Bildirim gonder" (Fire and forget)
 *    - Kullaniciya email git
 *    - Is bitti, mesaj silinsin
 *    - Kaybolsa bile cok onemli degil
 *
 * 2. Kafka - "Olaylari kaydet" (Event sourcing)
 *    - Her transaction'i kaydet
 *    - 7 gun sakla (veya daha fazla)
 *    - Denetim (audit) icin gerekli
 *    - Analiz ve raporlama icin
 *    - Fraud detection icin
 *
 * EVENT SOURCING PATTERN
 * ======================
 *
 * Geleneksel yaklasim:
 *   Veritabaninda sadece GUNCEL durum saklanir
 *   Hesap bakiyesi: 1000 TL (nasil oldu bilinmez)
 *
 * Event Sourcing:
 *   Tum olaylar saklanir, durum olaylardan turetilir
 *
 *   [HesapAcildi: 0 TL]
 *   [ParaYatirildi: +5000 TL]
 *   [TransferYapildi: -2000 TL]
 *   [FaturaOdendi: -1000 TL]
 *   [TransferAlindi: +1000 TL]
 *   ─────────────────────────
 *   Guncel bakiye: 3000 TL
 *
 * Avantajlar:
 * - Tam gecmis (audit trail)
 * - Replay yapilabilir
 * - Debugging kolayligi
 * - Temporal queries ("2 hafta once bakiye neydi?")
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaProducerService {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    /**
     * Transfer event'ini Kafka'ya gonder
     *
     * MESAJ YAPISI (Event Schema)
     * ===========================
     *
     * {
     *   "eventType": "TRANSFER_COMPLETED",
     *   "eventId": "uuid",
     *   "timestamp": "2024-01-15T10:30:00",
     *   "data": {
     *     "transactionId": 1,
     *     "fromAccountId": 1,
     *     "toAccountId": 2,
     *     "amount": 500.00
     *   }
     * }
     *
     * EVENT VERSIONING
     * ================
     *
     * Event sema'si degisebilir. Versiyonlama onemli:
     *
     * v1: { "amount": 500 }
     * v2: { "amount": 500, "currency": "TRY" }
     *
     * Backward compatibility icin:
     * - Yeni alanlar opsiyonel olmali
     * - Eski alanlar silinmemeli
     * - Schema Registry kullanilabilir (Avro/Protobuf)
     *
     * @param transactionId İşlem ID
     * @param fromAccountId Gönderen hesap ID
     * @param toAccountId Alıcı hesap ID
     * @param amount Transfer tutarı
     */
    public void sendTransferEvent(Long transactionId, Long fromAccountId,
                                   Long toAccountId, Double amount) {

        // Event payload olustur
        Map<String, Object> event = new HashMap<>();
        event.put("eventType", "TRANSFER_COMPLETED");
        event.put("eventId", java.util.UUID.randomUUID().toString());
        event.put("timestamp", LocalDateTime.now().toString());
        event.put("version", "1.0");

        // Event data
        Map<String, Object> data = new HashMap<>();
        data.put("transactionId", transactionId);
        data.put("fromAccountId", fromAccountId);
        data.put("toAccountId", toAccountId);
        data.put("amount", amount);
        data.put("currency", "TRY");
        event.put("data", data);

        /*
         * KEY KULLANIMI
         * ==============
         *
         * Key olmadan: Round-robin (rastgele partition)
         * Key ile: Ayni key ayni partition'a
         *
         * fromAccountId'yi key olarak kullaniyoruz:
         * - Ayni hesaptan yapilan transferler ayni partition'a gider
         * - Siralama korunur (ordering guarantee)
         *
         * Ornek:
         * Hesap 1'den 3 transfer: Hepsi Partition 0'a
         * Hesap 2'den 2 transfer: Hepsi Partition 1'e
         *
         * Boylece bir hesabin islem gecmisi sirali kalir!
         */
        String key = String.valueOf(fromAccountId);

        /*
         * ASYNC GONDERIM
         * ==============
         *
         * kafkaTemplate.send() CompletableFuture dondurur.
         * - Mesaj hemen gonderilmez, buffer'a eklenir
         * - Batch oluşunca veya linger.ms dolunca gonderilir
         *
         * Callback ile sonucu takip edebiliriz:
         * - Basarili: partition ve offset bilgisi
         * - Basarisiz: hata mesaji
         *
         * Production'da:
         * - Hatalari loglama
         * - Metrikleri toplama
         * - Alerting
         */
        CompletableFuture<SendResult<String, Object>> future =
                kafkaTemplate.send(KafkaConfig.TRANSACTION_TOPIC, key, event);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                /*
                 * BASARILI GONDERIM
                 * =================
                 *
                 * RecordMetadata icindeki bilgiler:
                 * - topic: Mesajin gittigi topic
                 * - partition: Hangi partition'a gitti
                 * - offset: Partition icindeki pozisyon
                 * - timestamp: Mesaj zamani
                 *
                 * Bu bilgiler debugging ve monitoring icin onemli!
                 */
                log.info("╔══════════════════════════════════════════════════════════════");
                log.info("║ KAFKA EVENT GONDERILDI");
                log.info("╠══════════════════════════════════════════════════════════════");
                log.info("║ Topic: {}", result.getRecordMetadata().topic());
                log.info("║ Partition: {}", result.getRecordMetadata().partition());
                log.info("║ Offset: {}", result.getRecordMetadata().offset());
                log.info("║ Key: {}", key);
                log.info("║ Event: {}", event);
                log.info("╚══════════════════════════════════════════════════════════════");
            } else {
                /*
                 * HATA DURUMU
                 * ===========
                 *
                 * Olasi hatalar:
                 * - NetworkException: Broker'a ulasilamadi
                 * - TimeoutException: Timeout asildi
                 * - SerializationException: Mesaj serialize edilemedi
                 * - RecordTooLargeException: Mesaj cok buyuk
                 *
                 * Retry mekanizmasi otomatik calisir (retries=3)
                 * Eger retry da basarisiz olursa bu callback cagrilir
                 */
                log.error("╔══════════════════════════════════════════════════════════════");
                log.error("║ KAFKA EVENT GONDERILEMEDI!");
                log.error("╠══════════════════════════════════════════════════════════════");
                log.error("║ Hata: {}", ex.getMessage());
                log.error("║ Event: {}", event);
                log.error("╚══════════════════════════════════════════════════════════════");

                /*
                 * HATA YONETIMI STRATEJILERI
                 * ==========================
                 *
                 * 1. Dead Letter Topic (DLT)
                 *    - Gonderilemeyenleri baska topic'e yaz
                 *    - Sonra manuel incele
                 *
                 * 2. Database Fallback
                 *    - Hatali mesajlari veritabanina yaz
                 *    - Scheduled job ile tekrar dene
                 *
                 * 3. Alerting
                 *    - Slack/Email notification
                 *    - Monitoring dashboard
                 */
            }
        });
    }

    /**
     * Generic event gonderimi
     *
     * Farkli event tipleri icin kullanilabilir:
     * - ACCOUNT_CREATED
     * - ACCOUNT_CLOSED
     * - BALANCE_UPDATED
     * - FRAUD_DETECTED
     */
    public void sendEvent(String eventType, String key, Map<String, Object> data) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventType", eventType);
        event.put("eventId", java.util.UUID.randomUUID().toString());
        event.put("timestamp", LocalDateTime.now().toString());
        event.put("version", "1.0");
        event.put("data", data);

        kafkaTemplate.send(KafkaConfig.TRANSACTION_TOPIC, key, event)
                .whenComplete((result, ex) -> {
                    if (ex == null) {
                        log.info("Kafka event gonderildi: type={}, partition={}, offset={}",
                                eventType,
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    } else {
                        log.error("Kafka event gonderilemedi: type={}, hata={}",
                                eventType, ex.getMessage());
                    }
                });
    }
}
