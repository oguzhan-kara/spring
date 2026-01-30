package com.ing.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                         API GATEWAY APPLICATION                               ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Spring Cloud Gateway ile microservice'lere tek giris noktasi.                ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * SPRING CLOUD GATEWAY NASIL CALISIR?
 * ====================================
 *
 * 1. Client istegi gelir: GET http://gateway:8090/api/accounts
 *
 * 2. Gateway ROUTE'lari kontrol eder:
 *    - Path /api/accounts/** eslesir mi? EVET
 *    - Predicate'ler saglanir mi? EVET
 *
 * 3. FILTER'lar calisir:
 *    - Pre-filters (istek oncesi): Logging, Authentication
 *    - Routing yapilir
 *    - Post-filters (response sonrasi): Header ekleme
 *
 * 4. Istek ilgili servise yonlendirilir:
 *    lb://account-service/api/accounts
 *    (lb = load balanced, Eureka'dan adres alir)
 *
 * 5. Response client'a doner
 *
 * ROUTE YAPISI
 * ============
 *
 * Route = Predicate + Filter + URI
 *
 * Predicate: Isteg bu route ile eslesir mi?
 * - Path: /api/accounts/**
 * - Method: GET, POST
 * - Header: X-Custom-Header
 * - Query: ?param=value
 *
 * Filter: Istek/response uzerinde ne yapilacak?
 * - AddRequestHeader
 * - AddResponseHeader
 * - RewritePath
 * - CircuitBreaker
 * - RateLimiter
 *
 * URI: Hedef servis
 * - lb://service-name (load balanced)
 * - http://hostname:port (direkt)
 *
 * LOAD BALANCING
 * ==============
 *
 * lb:// prefix'i Load Balancer'i aktif eder.
 * Eureka'dan servis instance'larini alir ve round-robin ile dagitir.
 *
 * Ornek: account-service 3 instance calisiyorsa
 * 1. istek -> instance 1
 * 2. istek -> instance 2
 * 3. istek -> instance 3
 * 4. istek -> instance 1 (tekrar)
 */
@SpringBootApplication
@EnableDiscoveryClient  // Eureka client olarak kaydol
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
