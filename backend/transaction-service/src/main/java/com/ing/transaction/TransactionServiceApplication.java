package com.ing.transaction;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                     TRANSACTION SERVICE APPLICATION                           ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Hesaplar arasi para transferi servisi.                                       ║
 * ║ Feign Client ile Account Service'e baglanir.                                 ║
 * ║ RabbitMQ ile Notification Service'e event gonderir.                          ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * BU SERVISTE OGRENECEKLERINIZ:
 * ==============================
 *
 * 1. FEIGN CLIENT
 *    - Declarative REST Client
 *    - Servisler arasi senkron iletisim
 *
 * 2. EUREKA INTEGRATION
 *    - Service Discovery kullanimi
 *    - Load balanced istekler
 *
 * 3. RABBITMQ PRODUCER
 *    - Asenkron event gondermeme
 *    - Event-driven architecture
 *
 * ISLEM AKISI
 * ===========
 *
 * 1. Kullanici transfer istegi yapar
 *    POST /api/transactions/transfer
 *    { fromAccountId: 1, toAccountId: 2, amount: 500 }
 *
 * 2. Transaction Service, Account Service'i FEIGN ile cagir:
 *    - Kaynak hesaptan para cek (withdraw)
 *    - Hedef hesaba para yatir (deposit)
 *
 * 3. Transaction kaydini veritabanina kaydet
 *
 * 4. RabbitMQ'ya "TransferCompleted" event'i gonder
 *
 * 5. Notification Service event'i dinler ve bildirim gonderir
 */
@SpringBootApplication
@EnableDiscoveryClient  // Eureka client olarak kaydol
@EnableFeignClients     // Feign Client'lari aktif et
public class TransactionServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(TransactionServiceApplication.class, args);
    }
}
