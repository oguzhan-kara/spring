package com.ing.transaction.client;

import com.ing.transaction.dto.AccountDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                           FEIGN CLIENT                                        ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Account Service'i cagirmak icin DECLARATIVE REST Client.                     ║
 * ║ Interface tanimlayin, Spring implementasyonu otomatik olusturur!             ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * FEIGN CLIENT NASIL CALISIR?
 * ===========================
 *
 * 1. Interface tanimlayin ve @FeignClient ile isaretleyin
 * 2. Her metod bir REST endpoint'e karsilik gelir
 * 3. Spring, runtime'da bu interface'in implementasyonunu olusturur
 * 4. Metod cagrildiginda HTTP istegi yapilir
 *
 * @FeignClient PARAMETRELERI
 * ==========================
 *
 * name/value: Hedef servisin adi (Eureka'daki isim)
 *
 * url: Sabit URL (Eureka kullanilmazsa)
 *      @FeignClient(name = "account-service", url = "http://localhost:8080")
 *
 * path: Tum endpoint'lere eklenecek prefix
 *       @FeignClient(name = "account-service", path = "/api")
 *
 * fallback: Circuit breaker acildiginda kullanilacak fallback sinifi
 *           @FeignClient(name = "account-service", fallback = AccountClientFallback.class)
 *
 * LOAD BALANCING
 * ==============
 *
 * Feign + Eureka kombinasyonu otomatik load balancing saglar.
 *
 * 1. Feign, "account-service" adini Eureka'dan sorgular
 * 2. Eureka, tum account-service instance'larini doner
 * 3. Feign, round-robin ile bir instance secer
 * 4. Istek secilen instance'a gonderilir
 *
 * Ornek: account-service 3 instance calisiyorsa
 * - accountClient.getAccount(1L) -> Instance 1
 * - accountClient.getAccount(2L) -> Instance 2
 * - accountClient.getAccount(3L) -> Instance 3
 * - accountClient.getAccount(4L) -> Instance 1 (tekrar)
 *
 * TIMEOUT AYARLARI
 * ================
 *
 * application.yml'de ayarlanir:
 *
 * spring:
 *   cloud:
 *     openfeign:
 *       client:
 *         config:
 *           default:
 *             connectTimeout: 5000
 *             readTimeout: 5000
 */
@FeignClient(
    name = "account-service",  // Eureka'daki servis adi
    path = "/api/accounts"     // Tum endpoint'lerin prefix'i
)
public interface AccountClient {

    /**
     * Hesap bilgisini getir
     *
     * Ornek istek:
     * GET http://account-service/api/accounts/1
     *
     * @PathVariable: URL'deki {id} degerini yakalar
     *
     * NOT: Feign ile @PathVariable kullanirken
     * value belirtmek ZORUNLU:
     * @PathVariable("id") (dogru)
     * @PathVariable (hatali olabilir)
     */
    @GetMapping("/{id}")
    AccountDTO getAccount(@PathVariable("id") Long id);

    /**
     * Hesaptan para cek
     *
     * Ornek istek:
     * POST http://account-service/api/accounts/1/withdraw?amount=500
     *
     * @RequestParam: Query parameter
     */
    @PostMapping("/{id}/withdraw")
    AccountDTO withdraw(
        @PathVariable("id") Long id,
        @RequestParam("amount") BigDecimal amount
    );

    /**
     * Hesaba para yatir
     *
     * Ornek istek:
     * POST http://account-service/api/accounts/1/deposit?amount=500
     */
    @PostMapping("/{id}/deposit")
    AccountDTO deposit(
        @PathVariable("id") Long id,
        @RequestParam("amount") BigDecimal amount
    );

    /**
     * ╔══════════════════════════════════════════════════════════════════════════╗
     * ║                    FEIGN HATA YONETIMI                                    ║
     * ╠══════════════════════════════════════════════════════════════════════════╣
     * ║                                                                           ║
     * ║ Feign, HTTP hatalarinda EXCEPTION firlatir:                               ║
     * ║                                                                           ║
     * ║ 4xx hatalar -> FeignException.FeignClientException                        ║
     * ║ 5xx hatalar -> FeignException.FeignServerException                        ║
     * ║                                                                           ║
     * ║ Bu exception'lari yakalayip anlamli hatalara cevirebilirsiniz:            ║
     * ║                                                                           ║
     * ║ try {                                                                     ║
     * ║     accountClient.withdraw(1L, amount);                                   ║
     * ║ } catch (FeignException.NotFound e) {                                     ║
     * ║     throw new AccountNotFoundException("Hesap bulunamadi");               ║
     * ║ } catch (FeignException.BadRequest e) {                                   ║
     * ║     throw new InsufficientBalanceException("Yetersiz bakiye");            ║
     * ║ }                                                                         ║
     * ║                                                                           ║
     * ║ VEYA ErrorDecoder kullanin (daha temiz):                                  ║
     * ║                                                                           ║
     * ║ @Bean                                                                     ║
     * ║ public ErrorDecoder errorDecoder() {                                      ║
     * ║     return new CustomErrorDecoder();                                      ║
     * ║ }                                                                         ║
     * ╚══════════════════════════════════════════════════════════════════════════╝
     */
}
