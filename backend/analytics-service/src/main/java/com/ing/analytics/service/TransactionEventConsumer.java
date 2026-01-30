package com.ing.analytics.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.DoubleAdder;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                      KAFKA TRANSACTION EVENT CONSUMER                         ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Transaction event'lerini Kafka'dan okuyup analiz eden servis.                ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * @KafkaListener ANNOTATION'I
 * ===========================
 *
 * Spring Kafka'nin temel annotation'i.
 * Metodu Kafka consumer'a donusturur.
 *
 * PARAMETRELER:
 *
 * 1. topics: Dinlenecek topic(ler)
 *    @KafkaListener(topics = "transaction-events")
 *    @KafkaListener(topics = {"topic1", "topic2"})
 *
 * 2. groupId: Consumer group ID
 *    Ayni group'taki consumer'lar partition'lari paylaşır
 *    @KafkaListener(groupId = "analytics-group")
 *
 * 3. concurrency: Paralel consumer sayisi
 *    @KafkaListener(concurrency = "3")
 *    3 thread, her biri farkli partition'lardan okur
 *
 * 4. containerFactory: Ozel ayarlar icin
 *    @KafkaListener(containerFactory = "batchFactory")
 *
 * METOD PARAMETRELERI:
 *
 * 1. Sadece mesaj:
 *    void listen(String message)
 *
 * 2. ConsumerRecord (tum metadata):
 *    void listen(ConsumerRecord<String, Object> record)
 *    - record.topic()
 *    - record.partition()
 *    - record.offset()
 *    - record.key()
 *    - record.value()
 *    - record.timestamp()
 *
 * 3. Acknowledgment (manual commit):
 *    void listen(String message, Acknowledgment ack)
 *    ack.acknowledge(); // Offset commit
 *
 * 4. @Header ile metadata:
 *    void listen(String message,
 *                @Header(KafkaHeaders.RECEIVED_PARTITION) int partition)
 */
@Service
@Slf4j
public class TransactionEventConsumer {

    /**
     * ISTATISTIK SAYACLARI
     * ====================
     *
     * Thread-safe veri yapilari kullaniyoruz cunku
     * birden fazla consumer thread ayni anda calisabilir.
     *
     * - AtomicInteger: Thread-safe int sayac
     * - AtomicLong: Thread-safe long sayac
     * - DoubleAdder: Thread-safe double toplama (performansli)
     * - ConcurrentHashMap: Thread-safe Map
     */
    private final AtomicInteger totalTransactions = new AtomicInteger(0);
    private final DoubleAdder totalAmount = new DoubleAdder();
    private final AtomicLong largestTransaction = new AtomicLong(0);
    private final ConcurrentHashMap<Long, AtomicInteger> accountTransactionCount = new ConcurrentHashMap<>();

    /**
     * Transaction event'lerini dinle
     *
     * ONEMLI KONSEPTLER:
     *
     * 1. AT-LEAST-ONCE DELIVERY
     *    - Her mesaj EN AZ bir kez islenir
     *    - Duplicate olabilir (retry durumunda)
     *    - IDEMPOTENT olmak onemli!
     *
     * 2. ORDERING
     *    - Ayni partition icinde SIRALI
     *    - Farkli partition'lar arasi sira YOK
     *    - Key ile ayni hesabin islemleri ayni partition'a gider
     *
     * 3. BACKPRESSURE
     *    - Consumer yavas kalirsa?
     *    - Kafka bekler, mesajlar kaybolmaz
     *    - Consumer lag metrigi izlenmeli
     */
    @KafkaListener(
            topics = "transaction-events",
            groupId = "analytics-service-group",
            /*
             * CONCURRENCY
             * ===========
             * Kac consumer thread calisacak?
             * - concurrency <= partition sayisi olmali
             * - Fazla thread bos bekler
             *
             * Ornegimizde 3 partition var, 3 thread kullaniyoruz.
             */
            concurrency = "3"
    )
    public void consumeTransactionEvent(ConsumerRecord<String, Map<String, Object>> record) {
        /*
         * LOG DETAYLARI
         * =============
         *
         * Production'da bu kadar detayli log olmaz,
         * ama ogrenme amacli butun metadata'yi logluyoruz.
         */
        log.info("╔══════════════════════════════════════════════════════════════════════════");
        log.info("║                    KAFKA EVENT ALINDI                                     ");
        log.info("╠══════════════════════════════════════════════════════════════════════════");
        log.info("║ Topic: {}", record.topic());
        log.info("║ Partition: {}", record.partition());
        log.info("║ Offset: {}", record.offset());
        log.info("║ Key: {}", record.key());
        log.info("║ Timestamp: {}", record.timestamp());
        log.info("║ Value: {}", record.value());
        log.info("╚══════════════════════════════════════════════════════════════════════════");

        try {
            // Event verisini isle
            processEvent(record.value());

        } catch (Exception e) {
            /*
             * HATA YONETIMI
             * =============
             *
             * Exception firlatilirsa:
             * - Default: Mesaj tekrar denenir (retry)
             * - Max retry asilirsa: Dead Letter Topic'e gider (ayarlanmissa)
             *
             * BEST PRACTICES:
             * - Gecici hatalar (network): Retry
             * - Kalici hatalar (invalid data): DLT'ye gonder, ilerle
             * - Alert/monitoring sistemi kurulmali
             */
            log.error("Event islenirken hata: {}", e.getMessage(), e);
            // Hatali event'i DLT'ye gonderebiliriz
            // veya hata tablosuna kaydedebiliriz
        }
    }

    /**
     * Event'i isle ve istatistikleri guncelle
     */
    private void processEvent(Map<String, Object> event) {
        if (event == null) {
            log.warn("Bos event alindi, atlanıyor");
            return;
        }

        String eventType = (String) event.get("eventType");
        log.info("Event tipi: {}", eventType);

        if ("TRANSFER_COMPLETED".equals(eventType)) {
            processTransferEvent(event);
        }
        // Diger event tipleri icin else-if eklenebilir
        // else if ("ACCOUNT_CREATED".equals(eventType)) { ... }
    }

    /**
     * Transfer event'ini isle
     *
     * IDEMPOTENCY
     * ===========
     *
     * Ayni event birden fazla kez gelebilir (retry durumunda).
     * Idempotent islem: Ayni girdi ile cagrildiginda ayni sonuc
     *
     * Ornek:
     * - NON-IDEMPOTENT: balance += amount (her seferinde artar)
     * - IDEMPOTENT: processedEvents.contains(eventId) ? skip : process
     *
     * Bu ornekte istatistik sayaclari kullaniyoruz.
     * Gercek projede eventId kontrolu yapilmali!
     */
    @SuppressWarnings("unchecked")
    private void processTransferEvent(Map<String, Object> event) {
        Map<String, Object> data = (Map<String, Object>) event.get("data");
        if (data == null) {
            log.warn("Event data bos");
            return;
        }

        // Transaction bilgilerini cikar
        Long transactionId = ((Number) data.get("transactionId")).longValue();
        Long fromAccountId = ((Number) data.get("fromAccountId")).longValue();
        Long toAccountId = ((Number) data.get("toAccountId")).longValue();
        Double amount = ((Number) data.get("amount")).doubleValue();

        log.info("Transfer isleniyor: id={}, from={}, to={}, amount={}",
                transactionId, fromAccountId, toAccountId, amount);

        // Istatistikleri guncelle
        updateStatistics(fromAccountId, toAccountId, amount);

        // Anomali kontrolu (basit ornek)
        checkForAnomalies(fromAccountId, amount);

        log.info("Transfer basariyla islendi: transactionId={}", transactionId);
    }

    /**
     * Istatistikleri guncelle
     */
    private void updateStatistics(Long fromAccountId, Long toAccountId, Double amount) {
        // Toplam islem sayisi
        int currentTotal = totalTransactions.incrementAndGet();

        // Toplam miktar
        totalAmount.add(amount);

        // En buyuk islem
        long amountInCents = (long) (amount * 100);
        largestTransaction.updateAndGet(current -> Math.max(current, amountInCents));

        // Hesap bazli islem sayisi
        accountTransactionCount
                .computeIfAbsent(fromAccountId, k -> new AtomicInteger(0))
                .incrementAndGet();
        accountTransactionCount
                .computeIfAbsent(toAccountId, k -> new AtomicInteger(0))
                .incrementAndGet();

        log.info("╔══════════════════════════════════════════════════════════════════════════");
        log.info("║                    GUNCEL ISTATISTIKLER                                   ");
        log.info("╠══════════════════════════════════════════════════════════════════════════");
        log.info("║ Toplam islem sayisi: {}", currentTotal);
        log.info("║ Toplam transfer miktari: {} TL", String.format("%.2f", totalAmount.sum()));
        log.info("║ Ortalama islem miktari: {} TL", String.format("%.2f", totalAmount.sum() / currentTotal));
        log.info("║ En buyuk islem: {} TL", String.format("%.2f", largestTransaction.get() / 100.0));
        log.info("╚══════════════════════════════════════════════════════════════════════════");
    }

    /**
     * Anomali kontrolu (basit fraud detection ornegi)
     *
     * GERCEK FRAUD DETECTION
     * ======================
     *
     * Gercek sistemlerde cok daha karmasik kurallar kullanilir:
     *
     * 1. Esik Bazli Kurallar
     *    - Tek islemde X TL ustu
     *    - Gunluk toplam Y TL ustu
     *    - Gece yarisi yurtdisi transferi
     *
     * 2. Pattern Bazli
     *    - Kisa surede cok sayida islem
     *    - Farkli IP'lerden islem
     *    - Alisilmadik lokasyon
     *
     * 3. Machine Learning
     *    - Gecmis verilere dayali model
     *    - Anomaly detection algoritmalari
     *    - Kafka Streams ile real-time analiz
     *
     * Bu ornekte basit esik kontrolu yapiyoruz.
     */
    private void checkForAnomalies(Long accountId, Double amount) {
        // Yuksek miktarli transfer kontrolu
        if (amount > 50000) {
            log.warn("⚠️ ANOMALI TESPIT EDILDI!");
            log.warn("⚠️ Yuksek miktarli transfer: {} TL", amount);
            log.warn("⚠️ Hesap ID: {}", accountId);
            log.warn("⚠️ Aksiyon: Fraud ekibine bildirim gonderilmeli!");
            // alertService.sendFraudAlert(accountId, amount);
        }

        // Hesabin islem sayisi kontrolu
        AtomicInteger count = accountTransactionCount.get(accountId);
        if (count != null && count.get() > 10) {
            log.warn("⚠️ ANOMALI TESPIT EDILDI!");
            log.warn("⚠️ Yuksek islem frekansi: {} islem", count.get());
            log.warn("⚠️ Hesap ID: {}", accountId);
            log.warn("⚠️ Aksiyon: Hesap incelenmeli!");
        }
    }

    /**
     * Istatistikleri API uzerinden sunmak icin
     */
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new ConcurrentHashMap<>();
        stats.put("totalTransactions", totalTransactions.get());
        stats.put("totalAmount", totalAmount.sum());
        stats.put("averageAmount", totalTransactions.get() > 0
                ? totalAmount.sum() / totalTransactions.get() : 0);
        stats.put("largestTransaction", largestTransaction.get() / 100.0);
        stats.put("accountStats", accountTransactionCount);
        return stats;
    }
}
