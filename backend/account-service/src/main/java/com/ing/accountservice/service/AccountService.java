package com.ing.accountservice.service;

import com.ing.accountservice.dto.AccountDTO;
import com.ing.accountservice.dto.CreateAccountRequest;
import com.ing.accountservice.entity.Account;
import com.ing.accountservice.entity.Account.AccountStatus;
import com.ing.accountservice.entity.Account.AccountType;
import com.ing.accountservice.exception.AccountNotFoundException;
import com.ing.accountservice.exception.DuplicateAccountException;
import com.ing.accountservice.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                           SERVICE LAYER NEDIR?                                ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Service katmani, uygulamanin IS MANTIGI'ni (business logic) icerir.          ║
 * ║ Controller ve Repository arasinda kopru gorevi gorur.                        ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * KATMANLI MIMARI (Layered Architecture)
 * ======================================
 *
 *     ┌─────────────────┐
 *     │   Controller    │  <- HTTP isteklerini karsilar
 *     └────────┬────────┘
 *              │
 *              ▼
 *     ┌─────────────────┐
 *     │    Service      │  <- Is mantigi (BU KATMAN)
 *     └────────┬────────┘
 *              │
 *              ▼
 *     ┌─────────────────┐
 *     │   Repository    │  <- Veritabani islemleri
 *     └────────┬────────┘
 *              │
 *              ▼
 *     ┌─────────────────┐
 *     │    Database     │
 *     └─────────────────┘
 *
 * NEDEN SERVICE KATMANI?
 * ======================
 *
 * 1. SEPARATION OF CONCERNS (Sorumluluk Ayrimi)
 *    - Controller: sadece HTTP ile ilgilenir
 *    - Service: is kurallarini uygular
 *    - Repository: veritabani ile ilgilenir
 *
 * 2. REUSABILITY (Tekrar Kullanilabilirlik)
 *    - Ayni is mantigi farkli controller'lardan cagrilabilir
 *    - REST API, GraphQL, CLI hepsi ayni service'i kullanabilir
 *
 * 3. TESTABILITY (Test Edilebilirlik)
 *    - Service bagimsiz test edilebilir
 *    - Repository mock'lanabilir
 *
 * 4. TRANSACTION MANAGEMENT
 *    - @Transactional ile transaction sinirlarini belirleriz
 *    - Birden fazla repository islemini tek transaction'da yapariz
 */

/*
 * @Service ANNOTATION'I
 * =====================
 * Bu sinifin bir Spring Bean'i oldugunu ve Service katmaninda
 * oldugunu belirtir. @Component'in ozel bir turudur.
 *
 * @Component vs @Service vs @Repository vs @Controller
 * Hepsi ayni isi yapar (Bean kaydeder) ama semantik fark var:
 * - @Component  : Genel amacli bean
 * - @Service    : Is mantigi iceren bean
 * - @Repository : Veri erisim katmani bean'i (exception translation da yapar)
 * - @Controller : Web katmani bean'i
 */
@Service

/*
 * @RequiredArgsConstructor (Lombok)
 * =================================
 * final field'lar icin constructor olusturur.
 *
 * Bu annotation olmadan su kodu elle yazardik:
 * ```java
 * private final AccountRepository accountRepository;
 *
 * public AccountService(AccountRepository accountRepository) {
 *     this.accountRepository = accountRepository;
 * }
 * ```
 *
 * CONSTRUCTOR INJECTION
 * =====================
 * Spring'de 3 tur dependency injection var:
 *
 * 1. Field Injection (ONERILMEZ):
 *    @Autowired
 *    private AccountRepository repository;
 *    - Test edilmesi zor
 *    - Bagimliligin gorunurlugu dusuk
 *
 * 2. Setter Injection:
 *    @Autowired
 *    public void setRepository(AccountRepository repository) {...}
 *    - Opsiyonel bagimliliklar icin uygun
 *
 * 3. Constructor Injection (ONERILEN):
 *    public AccountService(AccountRepository repository) {...}
 *    - Bagimliliklar acikca gorunur
 *    - Immutable (final) olabilir
 *    - Test edilmesi kolay
 */
@RequiredArgsConstructor

/*
 * @Slf4j (Lombok)
 * ===============
 * Logger olusturur: private static final Logger log = LoggerFactory.getLogger(AccountService.class);
 *
 * Loglama neden onemli?
 * - Debugging
 * - Monitoring
 * - Audit trail
 * - Production'da hata takibi
 *
 * Log seviyeleri (onceligine gore):
 * TRACE < DEBUG < INFO < WARN < ERROR
 *
 * log.trace("En detayli log");
 * log.debug("Gelistirme icin");
 * log.info("Genel bilgi");
 * log.warn("Uyari");
 * log.error("Hata");
 */
@Slf4j

/*
 * @Transactional (Class Level)
 * ============================
 * Sinif seviyesinde yazilirsa TUM metodlar transactional olur.
 *
 * readOnly = true:
 * - Performans optimizasyonu
 * - Hibernate dirty checking kapatilir
 * - Veritabani read replica'ya yonlendirebilir
 *
 * Metod seviyesinde override edilebilir.
 */
@Transactional(readOnly = true)
public class AccountService {

    private final AccountRepository accountRepository;

    /**
     * Tum hesaplari listele
     *
     * @return Hesap listesi (DTO olarak)
     *
     * STREAM API
     * ==========
     * Java 8 ile gelen fonksiyonel programlama ozelligi.
     *
     * .stream()         : Collection'i Stream'e cevirir
     * .map()            : Her elemani donusturur
     * .filter()         : Filtreleme yapar
     * .collect()        : Sonucu toplar
     * .forEach()        : Her eleman icin islem yapar
     * .findFirst()      : Ilk elemani alir
     * .reduce()         : Elemanlari birlestirip tek deger uretir
     */
    public List<AccountDTO> getAllAccounts() {
        log.info("Tum hesaplar getiriliyor");

        return accountRepository.findAll()
                .stream()
                .map(this::toDTO)  // Her Account'u AccountDTO'ya donustur
                .collect(Collectors.toList());
    }

    /**
     * ID ile hesap getir
     *
     * @param id Hesap ID
     * @return Hesap DTO
     * @throws AccountNotFoundException Hesap bulunamazsa
     *
     * OPTIONAL KULLANIMI
     * ==================
     * Java 8'de null kontrolu icin Optional sinifi eklendi.
     *
     * Eski yontem (null check):
     * ```java
     * Account account = repository.findById(id);
     * if (account == null) {
     *     throw new NotFoundException();
     * }
     * return account;
     * ```
     *
     * Yeni yontem (Optional):
     * ```java
     * return repository.findById(id)
     *     .orElseThrow(() -> new NotFoundException());
     * ```
     *
     * Optional metodlari:
     * - isPresent()    : Deger var mi?
     * - isEmpty()      : Deger yok mu? (Java 11+)
     * - get()          : Degeri al (dikkat: NoSuchElementException firlatabilir)
     * - orElse(def)    : Yoksa varsayilan deger
     * - orElseGet(sup) : Yoksa supplier'dan al
     * - orElseThrow()  : Yoksa exception firlat
     * - map()          : Degeri donustur
     * - filter()       : Kosul kontrolu
     */
    public AccountDTO getAccountById(Long id) {
        log.info("Hesap getiriliyor: id={}", id);

        return accountRepository.findById(id)
                .map(this::toDTO)
                .orElseThrow(() -> {
                    log.warn("Hesap bulunamadi: id={}", id);
                    return new AccountNotFoundException("Hesap bulunamadi: " + id);
                });
    }

    /**
     * Hesap numarasi ile hesap getir
     */
    public AccountDTO getAccountByNumber(String accountNumber) {
        log.info("Hesap getiriliyor: accountNumber={}", accountNumber);

        return accountRepository.findByAccountNumber(accountNumber)
                .map(this::toDTO)
                .orElseThrow(() -> {
                    log.warn("Hesap bulunamadi: accountNumber={}", accountNumber);
                    return new AccountNotFoundException("Hesap bulunamadi: " + accountNumber);
                });
    }

    /**
     * Yeni hesap olustur
     *
     * @Transactional (Method Level)
     * =============================
     * Bu metod yazma islemi yaptigi icin readOnly = false.
     * Class seviyesindeki @Transactional(readOnly = true) override edilir.
     *
     * TRANSACTION NEDIR?
     * ==================
     * Transaction, bir veya daha fazla veritabani isleminin
     * "ya hep ya hic" (all or nothing) prensibiyle calismasidir.
     *
     * ACID Prensipleri:
     * - Atomicity   : Tum islemler basarili olur veya hicbiri olmaz
     * - Consistency : Veritabani tutarli kalir
     * - Isolation   : Transaction'lar birbirini etkilemez
     * - Durability  : Basarili islemler kalici olur
     *
     * Ornek: Para transferi
     * ```
     * @Transactional
     * public void transfer(Long fromId, Long toId, BigDecimal amount) {
     *     Account from = repository.findById(fromId);
     *     Account to = repository.findById(toId);
     *
     *     from.setBalance(from.getBalance().subtract(amount));  // Para dusur
     *     to.setBalance(to.getBalance().add(amount));          // Para ekle
     *
     *     repository.save(from);
     *     repository.save(to);
     *     // Hata olursa her iki islem de geri alinir (rollback)
     * }
     * ```
     */
    @Transactional
    public AccountDTO createAccount(CreateAccountRequest request) {
        log.info("Yeni hesap olusturuluyor: holderName={}", request.getHolderName());

        // Benzersiz hesap numarasi olustur
        String accountNumber = generateAccountNumber();

        // Hesap numarasi zaten var mi kontrol et
        if (accountRepository.existsByAccountNumber(accountNumber)) {
            throw new DuplicateAccountException("Bu hesap numarasi zaten mevcut: " + accountNumber);
        }

        // Entity olustur (Builder pattern)
        Account account = Account.builder()
                .accountNumber(accountNumber)
                .holderName(request.getHolderName())
                .accountType(request.getAccountType())
                .balance(request.getInitialBalance())
                .status(AccountStatus.ACTIVE)
                .build();

        // Veritabanina kaydet
        Account savedAccount = accountRepository.save(account);

        log.info("Hesap olusturuldu: id={}, accountNumber={}", savedAccount.getId(), savedAccount.getAccountNumber());

        return toDTO(savedAccount);
    }

    /**
     * Hesaba para yatir
     */
    @Transactional
    public AccountDTO deposit(Long id, BigDecimal amount) {
        log.info("Para yatiriliyor: id={}, amount={}", id, amount);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Yatirilacak miktar pozitif olmalidir");
        }

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("Hesap bulunamadi: " + id));

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new IllegalStateException("Aktif olmayan hesaba para yatirilamaz");
        }

        account.setBalance(account.getBalance().add(amount));
        Account savedAccount = accountRepository.save(account);

        log.info("Para yatirildi: id={}, newBalance={}", id, savedAccount.getBalance());

        return toDTO(savedAccount);
    }

    /**
     * Hesaptan para cek
     */
    @Transactional
    public AccountDTO withdraw(Long id, BigDecimal amount) {
        log.info("Para cekiliyor: id={}, amount={}", id, amount);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Cekilecek miktar pozitif olmalidir");
        }

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("Hesap bulunamadi: " + id));

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new IllegalStateException("Aktif olmayan hesaptan para cekilemez");
        }

        if (account.getBalance().compareTo(amount) < 0) {
            throw new IllegalStateException("Yetersiz bakiye");
        }

        account.setBalance(account.getBalance().subtract(amount));
        Account savedAccount = accountRepository.save(account);

        log.info("Para cekildi: id={}, newBalance={}", id, savedAccount.getBalance());

        return toDTO(savedAccount);
    }

    /**
     * Hesap durumunu guncelle
     */
    @Transactional
    public AccountDTO updateStatus(Long id, AccountStatus newStatus) {
        log.info("Hesap durumu guncelleniyor: id={}, newStatus={}", id, newStatus);

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("Hesap bulunamadi: " + id));

        account.setStatus(newStatus);
        Account savedAccount = accountRepository.save(account);

        log.info("Hesap durumu guncellendi: id={}, status={}", id, newStatus);

        return toDTO(savedAccount);
    }

    /**
     * Hesap sil (soft delete yerine hard delete)
     *
     * SOFT DELETE vs HARD DELETE
     * ==========================
     *
     * Hard Delete: Veriyi tamamen siler
     * - DELETE FROM accounts WHERE id = ?
     *
     * Soft Delete: Veriyi silindi olarak isaretler
     * - UPDATE accounts SET deleted = true WHERE id = ?
     * - Veri kurtarma mumkun
     * - Audit trail korunur
     *
     * Production'da genellikle Soft Delete tercih edilir.
     * Bunun icin Entity'ye @SQLDelete ve @Where annotation'lari eklenir.
     */
    @Transactional
    public void deleteAccount(Long id) {
        log.info("Hesap siliniyor: id={}", id);

        if (!accountRepository.existsById(id)) {
            throw new AccountNotFoundException("Hesap bulunamadi: " + id);
        }

        accountRepository.deleteById(id);
        log.info("Hesap silindi: id={}", id);
    }

    /**
     * Hesap turune gore listele
     */
    public List<AccountDTO> getAccountsByType(AccountType type) {
        log.info("Hesaplar tuere gore getiriliyor: type={}", type);

        return accountRepository.findByAccountType(type)
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Hesap ara (isim ile)
     */
    public List<AccountDTO> searchAccounts(String holderName) {
        log.info("Hesap araniyor: holderName={}", holderName);

        return accountRepository.findByHolderNameContainingIgnoreCase(holderName)
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Benzersiz hesap numarasi olustur
     *
     * Gercek uygulamada:
     * - IBAN formatinda olabilir
     * - Banka kodu + sube kodu + hesap no
     * - Ozel algoritmalarla uretilir
     */
    private String generateAccountNumber() {
        return "TR" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }

    /**
     * Entity -> DTO donusumu
     *
     * MANUEL MAPPING vs LIBRARY
     * =========================
     *
     * Bu projede manuel mapping yapiyoruz.
     * Buyuk projelerde mapping library'leri kullanilir:
     *
     * 1. MapStruct (compile-time, performansli)
     *    @Mapper
     *    public interface AccountMapper {
     *        AccountDTO toDTO(Account account);
     *        Account toEntity(AccountDTO dto);
     *    }
     *
     * 2. ModelMapper (runtime, esnek)
     *    modelMapper.map(account, AccountDTO.class);
     *
     * 3. Dozer (runtime)
     */
    private AccountDTO toDTO(Account account) {
        return AccountDTO.builder()
                .id(account.getId())
                .accountNumber(account.getAccountNumber())
                .holderName(account.getHolderName())
                .balance(account.getBalance())
                .accountType(account.getAccountType())
                .status(account.getStatus())
                .createdAt(account.getCreatedAt())
                .updatedAt(account.getUpdatedAt())
                .build();
    }
}
