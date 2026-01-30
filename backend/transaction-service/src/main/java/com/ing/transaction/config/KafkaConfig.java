package com.ing.transaction.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.util.HashMap;
import java.util.Map;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                         KAFKA CONFIGURATION                                   ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Kafka producer ayarlarini ve topic tanimlarini icerir.                       ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * KAFKA TERMINOLOJI (TEKRAR)
 * ==========================
 *
 * ┌─────────────────────────────────────────────────────────────────────────────┐
 * │                           KAFKA MIMARISI                                     │
 * │                                                                              │
 * │   PRODUCER                    BROKER                     CONSUMER           │
 * │   (Uretici)                  (Sunucu)                   (Tuketici)          │
 * │                                                                              │
 * │   ┌─────────┐            ┌─────────────────┐           ┌─────────┐          │
 * │   │ Trans.  │  ──msg──►  │     TOPIC       │  ──msg──► │ Analiz  │          │
 * │   │ Service │            │ "transactions"  │           │ Service │          │
 * │   └─────────┘            │                 │           └─────────┘          │
 * │                          │  ┌───────────┐  │                                │
 * │                          │  │Partition 0│  │  Her partition                 │
 * │                          │  │[0][1][2]..│  │  siralı bir log                │
 * │                          │  └───────────┘  │                                │
 * │                          │  ┌───────────┐  │                                │
 * │                          │  │Partition 1│  │                                │
 * │                          │  │[0][1][2]..│  │                                │
 * │                          │  └───────────┘  │                                │
 * │                          └─────────────────┘                                │
 * │                                                                              │
 * └─────────────────────────────────────────────────────────────────────────────┘
 *
 * NEDEN PARTITION?
 * ================
 *
 * 1. Paralel İşleme:
 *    - 3 partition = 3 consumer ayni anda okuyabilir
 *    - Throughput artar
 *
 * 2. Siralama Garantisi:
 *    - SADECE ayni partition icinde sirali
 *    - Farkli partition'lar arasi sira garantisi YOK
 *
 * 3. Partition Secimi:
 *    - Key varsa: hash(key) % partition_count
 *    - Key yoksa: Round-robin
 *
 *    Ornek:
 *    accountId=1 -> hash(1) % 3 = partition 1
 *    accountId=2 -> hash(2) % 3 = partition 2
 *    accountId=1 -> hash(1) % 3 = partition 1 (ayni hesap ayni partition'a)
 *
 *    Boylece ayni hesabin islemleri sirali kalir!
 *
 * RETENTION (SAKLAMA SURESI)
 * ==========================
 *
 * Kafka mesajlari SAKLAR (RabbitMQ'dan farki).
 *
 * retention.ms = 604800000 (7 gun)
 * - 7 gun boyunca mesajlar silinmez
 * - Consumer istediginde tekrar okuyabilir
 * - Audit, analiz icin ideal
 *
 * REPLICATION (COKLU KOPYA)
 * =========================
 *
 * Hata toleransi icin partition'lar kopyalanir.
 *
 * replication-factor = 3
 * - Her partition 3 broker'da kopyalanir
 * - 1 broker cokerse, diger 2 devam eder
 *
 * Production'da: replication-factor >= 3
 * Development'ta: replication-factor = 1 (tek broker)
 */
@Configuration
public class KafkaConfig {

    /**
     * Bootstrap server adresi (application.yml'den)
     */
    @Value("${spring.kafka.bootstrap-servers:localhost:9092}")
    private String bootstrapServers;

    /**
     * Transaction topic'i
     *
     * TOPIC ISIMLENDIRME BEST PRACTICES
     * ==================================
     * - Kucuk harf kullan
     * - Tire (-) ile ayir
     * - Domain.entity.event formati
     *
     * Ornekler:
     * - transactions.transfer.completed
     * - accounts.balance.updated
     * - users.login.success
     */
    public static final String TRANSACTION_TOPIC = "transaction-events";

    /**
     * TOPIC OLUSTURMA
     * ===============
     *
     * Topic iki sekilde olusturulabilir:
     *
     * 1. Otomatik (auto.create.topics.enable=true)
     *    - İlk mesaj gonderildiginde otomatik olusur
     *    - Varsayilan partition ve replication kullanilir
     *    - Production'da KAPATILMALI!
     *
     * 2. Manuel (bu Bean ile)
     *    - Acikca partition sayisi ve replication belirtilir
     *    - Production icin tercih edilen yontem
     *
     * TopicBuilder kullanimi:
     * - name(): Topic adi
     * - partitions(): Partition sayisi
     * - replicas(): Replication factor
     * - config(): Ek ayarlar (retention, cleanup policy, vb.)
     */
    @Bean
    public NewTopic transactionTopic() {
        return TopicBuilder.name(TRANSACTION_TOPIC)
                /*
                 * PARTITION SAYISI
                 * =================
                 * - Daha fazla partition = Daha fazla paralel islem
                 * - Partition sayisi arttirilabilir ama AZALTILAMAZ!
                 * - Consumer sayisi <= Partition sayisi olmali
                 *
                 * Ornek:
                 * 3 partition, 5 consumer = 2 consumer bos bekler
                 * 5 partition, 3 consumer = Her consumer ~2 partition alir
                 */
                .partitions(3)
                /*
                 * REPLICATION FACTOR
                 * ===================
                 * - Kac broker'da kopyalanacak
                 * - Tek broker varsa 1 olmali
                 * - Production'da en az 3
                 */
                .replicas(1)
                /*
                 * EK KONFIGURASYON
                 * =================
                 * retention.ms: Mesaj saklama suresi
                 * cleanup.policy: delete (varsayilan) veya compact
                 * min.insync.replicas: Yazma icin gereken minimum replica
                 */
                .config("retention.ms", "604800000") // 7 gun
                .build();
    }

    /**
     * PRODUCER FACTORY
     * =================
     *
     * KafkaTemplate'in mesaj gondermek icin kullandigi factory.
     *
     * Producer ayarlari:
     *
     * 1. BOOTSTRAP_SERVERS: Kafka broker adresleri
     *    - Birden fazla broker: "broker1:9092,broker2:9092"
     *
     * 2. KEY_SERIALIZER: Mesaj anahtarini serialize et
     *    - StringSerializer: String key'ler icin
     *
     * 3. VALUE_SERIALIZER: Mesaj icerigini serialize et
     *    - JsonSerializer: Object'leri JSON'a cevirir
     *    - StringSerializer: Ham string icin
     *
     * 4. ACKS: Onay modu
     *    - "0": Onay bekleme (en hizli, en riskli)
     *    - "1": Leader onayı bekle (dengeli)
     *    - "all": Tum replica'lardan onay (en guvenli)
     *
     * 5. RETRIES: Hata durumunda yeniden deneme sayisi
     *
     * 6. LINGER_MS: Mesajlari biriktirip toplu gonderme suresi
     *    - 0: Hemen gonder
     *    - 5-100: Batch icin bekle (throughput artar)
     */
    @Bean
    public ProducerFactory<String, Object> producerFactory() {
        Map<String, Object> configProps = new HashMap<>();

        // Broker adresi
        configProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);

        // Serializer'lar
        configProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        configProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);

        // Guvenilirlik ayarlari
        configProps.put(ProducerConfig.ACKS_CONFIG, "all"); // Tum replica'lardan onay
        configProps.put(ProducerConfig.RETRIES_CONFIG, 3);  // 3 kez dene

        // Performans ayarlari
        configProps.put(ProducerConfig.LINGER_MS_CONFIG, 5); // 5ms batch bekle
        configProps.put(ProducerConfig.BATCH_SIZE_CONFIG, 16384); // 16KB batch

        return new DefaultKafkaProducerFactory<>(configProps);
    }

    /**
     * KAFKA TEMPLATE
     * ===============
     *
     * Mesaj gondermek icin kullanilan ana sinif.
     *
     * Kullanim:
     * ```java
     * // Basit mesaj gonder
     * kafkaTemplate.send("topic-name", message);
     *
     * // Key ile gonder (ayni key ayni partition'a)
     * kafkaTemplate.send("topic-name", key, message);
     *
     * // Belirli partition'a gonder
     * kafkaTemplate.send("topic-name", partition, key, message);
     *
     * // Callback ile (async sonuc al)
     * kafkaTemplate.send("topic-name", message)
     *     .addCallback(
     *         success -> log.info("Gonderildi"),
     *         failure -> log.error("Hata: " + failure.getMessage())
     *     );
     * ```
     */
    @Bean
    public KafkaTemplate<String, Object> kafkaTemplate() {
        return new KafkaTemplate<>(producerFactory());
    }
}
