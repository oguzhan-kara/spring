package com.ing.analytics;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                         ANALYTICS SERVICE                                     ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Kafka'dan transaction event'lerini dinleyen analiz servisi.                  ║
 * ║                                                                              ║
 * ║ BU SERVISIN GOREVLERI:                                                       ║
 * ║ - Transaction event'lerini consume et                                       ║
 * ║ - Istatistik hesapla ve sakla                                               ║
 * ║ - Anomali tespit et (fraud detection)                                       ║
 * ║ - Dashboard icin veri sagla                                                 ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * KAFKA CONSUMER LIFECYCLE
 * ========================
 *
 * 1. Uygulama baslar
 * 2. Kafka'ya baglanir
 * 3. Consumer Group'a katilir
 * 4. Partition assignment (rebalancing)
 * 5. Mesajlari okumaya baslar
 * 6. Her mesaj icin @KafkaListener metodu cagrilir
 * 7. Offset commit edilir (auto veya manual)
 * 8. Uygulama kapanirsa graceful shutdown
 *
 * REPLAY YETENEGI
 * ===============
 *
 * Kafka'nin en buyuk avantaji: REPLAY yapabilme.
 *
 * Senaryo: Yeni bir fraud detection algoritmasi gelistirdin
 * - RabbitMQ ile: Gecmis mesajlari gormek imkansiz
 * - Kafka ile: Offset'i baslangica cek, tum gecmisi yeniden isle
 *
 * Nasil?
 * 1. Yeni consumer group olustur: "fraud-detection-v2"
 * 2. auto-offset-reset: earliest
 * 3. Tum event'ler bastan okunur
 * 4. Yeni algoritma gecmis verilere uygulanir
 *
 * Bu ozellik:
 * - Bug fixing (hatali islenmis veriler)
 * - Yeni ozellik ekleme (gecmis verilere uygula)
 * - Analiz (belirli doneme bak)
 * icin cok degerli!
 */
@SpringBootApplication
@EnableDiscoveryClient
public class AnalyticsServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AnalyticsServiceApplication.class, args);
    }
}
