package com.ing.accountservice.controller;

import com.ing.accountservice.dto.AccountDTO;
import com.ing.accountservice.dto.CreateAccountRequest;
import com.ing.accountservice.entity.Account.AccountStatus;
import com.ing.accountservice.entity.Account.AccountType;
import com.ing.accountservice.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                           REST CONTROLLER NEDIR?                              ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ HTTP isteklerini karsilayan ve JSON response donduren siniftir.              ║
 * ║ API endpoint'lerinin tanimlandigi katmandir.                                 ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * REST (Representational State Transfer)
 * ======================================
 *
 * REST, web servisleri tasarlamak icin bir mimari stildir.
 * HTTP protokolunu kullanir.
 *
 * REST PRENSIPLERI
 * ================
 *
 * 1. Client-Server: Client ve server birbirinden bagimsiz
 * 2. Stateless: Her istek kendi basina yeterli bilgi tasir
 * 3. Uniform Interface: Tutarli URL yapisi
 * 4. Layered System: Katmanli mimari
 *
 * HTTP METODLARI ve ANLAMLARI
 * ===========================
 *
 * GET    : Veri okuma (READ)
 *          GET /api/accounts       -> Tum hesaplari listele
 *          GET /api/accounts/1     -> ID=1 olan hesabi getir
 *
 * POST   : Yeni kaynak olusturma (CREATE)
 *          POST /api/accounts      -> Yeni hesap olustur
 *
 * PUT    : Kaynak guncelleme (FULL UPDATE)
 *          PUT /api/accounts/1     -> ID=1 hesabi tamamen guncelle
 *
 * PATCH  : Kismi guncelleme (PARTIAL UPDATE)
 *          PATCH /api/accounts/1   -> ID=1 hesabin belirli alanlarini guncelle
 *
 * DELETE : Kaynak silme (DELETE)
 *          DELETE /api/accounts/1  -> ID=1 hesabi sil
 *
 * URL TASARIMI (Best Practices)
 * =============================
 *
 * IYI:
 * - /api/accounts              (cogul isim)
 * - /api/accounts/1            (ID ile)
 * - /api/accounts/1/transactions (iliskili kaynak)
 * - /api/accounts?type=SAVINGS (filtreleme)
 *
 * KOTU:
 * - /api/getAccounts           (fiil kullanma)
 * - /api/account               (tekil isim)
 * - /api/accounts/delete/1     (HTTP metodu yeterli)
 */

/*
 * @RestController
 * ================
 * @Controller + @ResponseBody birlesimi.
 * - @Controller: Bu sinif bir controller
 * - @ResponseBody: Metodlarin donus degeri JSON olarak serialize edilir
 */
@RestController

/*
 * @RequestMapping
 * ================
 * Temel URL path'ini belirler.
 * Tum endpoint'ler bu prefix ile baslar: /api/accounts
 */
@RequestMapping("/api/accounts")

/*
 * Lombok Annotations
 */
@RequiredArgsConstructor
@Slf4j

/*
 * OpenAPI/Swagger Annotations
 * ===========================
 * API dokumantasyonu icin kullanilir.
 * /swagger-ui.html adresinden gorulebilir.
 */
@Tag(name = "Account API", description = "Hesap yonetimi islemleri")
public class AccountController {

    private final AccountService accountService;

    /**
     * TUM HESAPLARI LISTELE
     *
     * GET /api/accounts
     *
     * @GetMapping: HTTP GET isteklerini karsilar
     *
     * ResponseEntity nedir?
     * =====================
     * HTTP response'un tamini temsil eder:
     * - Status code (200, 201, 404, vb.)
     * - Headers
     * - Body
     *
     * Neden ResponseEntity kullaniriz?
     * - Status code'u kontrol edebiliriz
     * - Header ekleyebiliriz
     * - Daha esnek response donebiliriz
     *
     * Alternatif olarak direkt List<AccountDTO> da donebilirsiniz,
     * bu durumda Spring otomatik 200 OK doner.
     */
    @GetMapping
    @Operation(summary = "Tum hesaplari listele", description = "Sistemdeki tum hesaplari getirir")
    @ApiResponse(responseCode = "200", description = "Basarili")
    public ResponseEntity<List<AccountDTO>> getAllAccounts() {
        log.info("GET /api/accounts - Tum hesaplar istendi");
        List<AccountDTO> accounts = accountService.getAllAccounts();
        return ResponseEntity.ok(accounts);  // 200 OK
    }

    /**
     * ID ILE HESAP GETIR
     *
     * GET /api/accounts/1
     *
     * @PathVariable: URL'deki degiskeni yakalar
     * /api/accounts/{id} -> {id} kismini yakalar
     *
     * Path Variable vs Query Parameter
     * =================================
     *
     * Path Variable: Zorunlu, kaynak kimlikler icin
     * - /api/accounts/1
     * - /api/users/john/orders/5
     *
     * Query Parameter: Opsiyonel, filtreleme/siralama icin
     * - /api/accounts?type=SAVINGS
     * - /api/accounts?page=1&size=10&sort=balance,desc
     */
    @GetMapping("/{id}")
    @Operation(summary = "ID ile hesap getir", description = "Belirtilen ID'ye sahip hesabi getirir")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Hesap bulundu"),
        @ApiResponse(responseCode = "404", description = "Hesap bulunamadi")
    })
    public ResponseEntity<AccountDTO> getAccountById(
            @Parameter(description = "Hesap ID", required = true)
            @PathVariable Long id) {

        log.info("GET /api/accounts/{} - Hesap istendi", id);
        AccountDTO account = accountService.getAccountById(id);
        return ResponseEntity.ok(account);
    }

    /**
     * HESAP NUMARASI ILE GETIR
     *
     * GET /api/accounts/number/TR1234567890123456
     */
    @GetMapping("/number/{accountNumber}")
    @Operation(summary = "Hesap numarasi ile getir")
    public ResponseEntity<AccountDTO> getAccountByNumber(
            @PathVariable String accountNumber) {

        log.info("GET /api/accounts/number/{} - Hesap istendi", accountNumber);
        AccountDTO account = accountService.getAccountByNumber(accountNumber);
        return ResponseEntity.ok(account);
    }

    /**
     * YENI HESAP OLUSTUR
     *
     * POST /api/accounts
     *
     * @PostMapping: HTTP POST isteklerini karsilar
     *
     * @RequestBody: HTTP request body'sini Java nesnesine donusturur
     * JSON -> Java Object (Deserialization)
     *
     * @Valid: Request body'sindeki validation annotation'larini calistirir
     * Validation basarisiz olursa MethodArgumentNotValidException firlatilir
     *
     * Ornek Request:
     * ```json
     * {
     *   "holderName": "Ahmet Yilmaz",
     *   "accountType": "CHECKING",
     *   "initialBalance": 1000.00
     * }
     * ```
     *
     * HTTP 201 Created
     * ================
     * Yeni kaynak olusturuldugunda 201 donmek best practice'tir.
     * Response header'inda Location: /api/accounts/1 da eklenebilir.
     */
    @PostMapping
    @Operation(summary = "Yeni hesap olustur", description = "Yeni bir banka hesabi olusturur")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Hesap olusturuldu"),
        @ApiResponse(responseCode = "400", description = "Gecersiz istek"),
        @ApiResponse(responseCode = "409", description = "Hesap zaten mevcut")
    })
    public ResponseEntity<AccountDTO> createAccount(
            @Valid @RequestBody CreateAccountRequest request) {

        log.info("POST /api/accounts - Yeni hesap olusturuluyor: {}", request.getHolderName());
        AccountDTO created = accountService.createAccount(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);  // 201 Created
    }

    /**
     * PARA YATIR
     *
     * POST /api/accounts/1/deposit?amount=500
     *
     * @RequestParam: Query parameter'i yakalar
     * ?amount=500 -> amount = 500
     *
     * RequestParam Ozellikleri:
     * - required = true (varsayilan): Zorunlu
     * - required = false: Opsiyonel
     * - defaultValue = "0": Varsayilan deger
     *
     * Ornek: @RequestParam(required = false, defaultValue = "10") int limit
     */
    @PostMapping("/{id}/deposit")
    @Operation(summary = "Para yatir", description = "Belirtilen hesaba para yatirir")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Para yatirildi"),
        @ApiResponse(responseCode = "400", description = "Gecersiz miktar"),
        @ApiResponse(responseCode = "404", description = "Hesap bulunamadi")
    })
    public ResponseEntity<AccountDTO> deposit(
            @PathVariable Long id,
            @RequestParam BigDecimal amount) {

        log.info("POST /api/accounts/{}/deposit?amount={}", id, amount);
        AccountDTO updated = accountService.deposit(id, amount);
        return ResponseEntity.ok(updated);
    }

    /**
     * PARA CEK
     *
     * POST /api/accounts/1/withdraw?amount=200
     */
    @PostMapping("/{id}/withdraw")
    @Operation(summary = "Para cek", description = "Belirtilen hesaptan para ceker")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Para cekildi"),
        @ApiResponse(responseCode = "400", description = "Yetersiz bakiye veya gecersiz miktar"),
        @ApiResponse(responseCode = "404", description = "Hesap bulunamadi")
    })
    public ResponseEntity<AccountDTO> withdraw(
            @PathVariable Long id,
            @RequestParam BigDecimal amount) {

        log.info("POST /api/accounts/{}/withdraw?amount={}", id, amount);
        AccountDTO updated = accountService.withdraw(id, amount);
        return ResponseEntity.ok(updated);
    }

    /**
     * HESAP DURUMUNU GUNCELLE
     *
     * PATCH /api/accounts/1/status?status=FROZEN
     *
     * @PatchMapping: Kismi guncelleme icin
     * Tum nesne yerine sadece belirli alanlari gunceller
     */
    @PatchMapping("/{id}/status")
    @Operation(summary = "Hesap durumunu guncelle")
    public ResponseEntity<AccountDTO> updateStatus(
            @PathVariable Long id,
            @RequestParam AccountStatus status) {

        log.info("PATCH /api/accounts/{}/status?status={}", id, status);
        AccountDTO updated = accountService.updateStatus(id, status);
        return ResponseEntity.ok(updated);
    }

    /**
     * HESAP SIL
     *
     * DELETE /api/accounts/1
     *
     * @DeleteMapping: HTTP DELETE isteklerini karsilar
     *
     * HTTP 204 No Content
     * ===================
     * Silme isleminde body donmedigimizde 204 kullanilir.
     * ResponseEntity.noContent() = 204 No Content
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Hesap sil", description = "Belirtilen hesabi siler")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Hesap silindi"),
        @ApiResponse(responseCode = "404", description = "Hesap bulunamadi")
    })
    public ResponseEntity<Void> deleteAccount(@PathVariable Long id) {
        log.info("DELETE /api/accounts/{}", id);
        accountService.deleteAccount(id);
        return ResponseEntity.noContent().build();  // 204 No Content
    }

    /**
     * HESAP TURUNE GORE FILTRELE
     *
     * GET /api/accounts/type/SAVINGS
     */
    @GetMapping("/type/{type}")
    @Operation(summary = "Hesap turune gore listele")
    public ResponseEntity<List<AccountDTO>> getAccountsByType(
            @PathVariable AccountType type) {

        log.info("GET /api/accounts/type/{}", type);
        List<AccountDTO> accounts = accountService.getAccountsByType(type);
        return ResponseEntity.ok(accounts);
    }

    /**
     * HESAP ARA (ISIMLE)
     *
     * GET /api/accounts/search?name=Ahmet
     *
     * Arama islemleri icin query parameter kullanmak best practice'tir.
     */
    @GetMapping("/search")
    @Operation(summary = "Hesap ara", description = "Hesap sahibi adina gore arama yapar")
    public ResponseEntity<List<AccountDTO>> searchAccounts(
            @RequestParam(name = "name") String holderName) {

        log.info("GET /api/accounts/search?name={}", holderName);
        List<AccountDTO> accounts = accountService.searchAccounts(holderName);
        return ResponseEntity.ok(accounts);
    }

    /**
     * ╔══════════════════════════════════════════════════════════════════════════╗
     * ║                        PAGINATION (SAYFALAMA)                             ║
     * ╠══════════════════════════════════════════════════════════════════════════╣
     * ║ Buyuk veri setlerini parcalar halinde getirmek icin kullanilir.          ║
     * ╚══════════════════════════════════════════════════════════════════════════╝
     *
     * PAGINATION OLMADAN (KOTU):
     * GET /api/accounts -> 1 milyon hesap doner! Memory ve network problemi.
     *
     * PAGINATION ILE (IYI):
     * GET /api/accounts?page=0&size=20 -> Sadece ilk 20 hesap doner.
     *
     * Spring Data JPA ile pagination cok kolay:
     *
     * ```java
     * @GetMapping
     * public Page<AccountDTO> getAllAccounts(
     *     @RequestParam(defaultValue = "0") int page,
     *     @RequestParam(defaultValue = "20") int size,
     *     @RequestParam(defaultValue = "id") String sortBy,
     *     @RequestParam(defaultValue = "asc") String sortDir
     * ) {
     *     Sort sort = sortDir.equalsIgnoreCase("desc")
     *         ? Sort.by(sortBy).descending()
     *         : Sort.by(sortBy).ascending();
     *
     *     Pageable pageable = PageRequest.of(page, size, sort);
     *     return accountRepository.findAll(pageable).map(this::toDTO);
     * }
     * ```
     *
     * Response ornegi:
     * {
     *   "content": [...],           // Veri listesi
     *   "totalElements": 1000,      // Toplam kayit
     *   "totalPages": 50,           // Toplam sayfa
     *   "number": 0,                // Mevcut sayfa (0-indexed)
     *   "size": 20,                 // Sayfa boyutu
     *   "first": true,              // Ilk sayfa mi?
     *   "last": false               // Son sayfa mi?
     * }
     */
}
