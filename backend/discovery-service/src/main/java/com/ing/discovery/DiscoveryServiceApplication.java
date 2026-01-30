package com.ing.discovery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                         EUREKA SERVER                                         ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Service Discovery merkezi. Tum microservice'ler buraya kaydolur.             ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * EUREKA NEDIR?
 * =============
 * Netflix tarafindan gelistirilen ve acik kaynaga sunulan Service Discovery cozumu.
 * AWS'de Netflix'in microservice mimarisinin temelini olusturur.
 *
 * EUREKA TERMINOLOJISI
 * ====================
 *
 * 1. EUREKA SERVER
 *    - Merkezi kayit sunucusu (bu uygulama)
 *    - Tum servislerin listesini tutar
 *    - Dashboard ile gorsellestirme saglar
 *
 * 2. EUREKA CLIENT
 *    - Eureka Server'a kaydolan servisler
 *    - Periyodik heartbeat gonderir
 *    - Diger servislerin adreslerini sorgular
 *
 * 3. SERVICE REGISTRY
 *    - Kayitli servislerin listesi
 *    - Her kayit: servis adi, IP, port, durum
 *
 * 4. HEARTBEAT
 *    - Servisin "ben yasiyorum" sinyali
 *    - Varsayilan: 30 saniyede bir
 *    - 3 heartbeat gelmezse servis "down" olur
 *
 * 5. SELF-PRESERVATION MODE
 *    - Ag sorunlarinda servisleri koruma modu
 *    - Cok fazla servis ayni anda "down" olursa aktif olur
 *    - Yanlis "down" isaretlemelerini onler
 *
 * EUREKA DASHBOARD
 * ================
 * http://localhost:8761 adresinden erisilebilir.
 *
 * Dashboard'da gorulenler:
 * - Kayitli servisler ve instance sayisi
 * - Her instance'in IP:PORT bilgisi
 * - Servis durumu (UP/DOWN)
 * - Son heartbeat zamani
 *
 * HIGH AVAILABILITY (HA)
 * ======================
 * Production'da birden fazla Eureka Server calistirilir.
 * Birbirleriyle senkronize olurlar (peer awareness).
 *
 * Eureka Server 1 <---> Eureka Server 2 <---> Eureka Server 3
 *
 * Bir Eureka cokerse diger Eureka'lar devam eder.
 */
@SpringBootApplication
@EnableEurekaServer  // Bu annotation Eureka Server'i aktif eder
public class DiscoveryServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(DiscoveryServiceApplication.class, args);
    }
}
