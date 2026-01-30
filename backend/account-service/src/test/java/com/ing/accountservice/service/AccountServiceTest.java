package com.ing.accountservice.service;

import com.ing.accountservice.dto.AccountDTO;
import com.ing.accountservice.dto.CreateAccountRequest;
import com.ing.accountservice.entity.Account;
import com.ing.accountservice.entity.Account.AccountStatus;
import com.ing.accountservice.entity.Account.AccountType;
import com.ing.accountservice.exception.AccountNotFoundException;
import com.ing.accountservice.repository.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                           UNIT TEST NEDIR?                                    ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Unit test, kodun en kucuk birimlerini (metod, sinif) izole olarak test       ║
 * ║ etmektir. Bagimliliklar mock'lanir, sadece test edilen birim calisir.        ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * TEST PIRAMIDI
 * =============
 *
 *         /\
 *        /  \      E2E Tests (az, yavas, pahali)
 *       /    \
 *      /──────\    Integration Tests (orta)
 *     /        \
 *    /──────────\  Unit Tests (cok, hizli, ucuz)
 *   ──────────────
 *
 * UNIT TEST vs INTEGRATION TEST vs E2E TEST
 * ==========================================
 *
 * Unit Test:
 * - Tek bir birimi test eder (service, repository)
 * - Bagimliliklar mock'lanir
 * - Cok hizli calisir
 * - Ornek: AccountService.deposit() metodunu test et
 *
 * Integration Test:
 * - Birden fazla birimin birlikte calismasini test eder
 * - Gercek veritabani kullanilabilir (H2)
 * - Orta hizda calisir
 * - Ornek: Controller -> Service -> Repository zincirini test et
 *
 * E2E (End-to-End) Test:
 * - Tum sistemi bastan sona test eder
 * - Gercek ortama yakin
 * - Yavas calisir
 * - Ornek: UI'dan hesap olustur, veritabanini kontrol et
 *
 * TDD (TEST-DRIVEN DEVELOPMENT) NEDIR?
 * ====================================
 *
 * TDD, once test yazilan, sonra kod yazilan bir gelistirme metodolojisidir.
 *
 * TDD Dongusu:
 * 1. RED   - Basarisiz test yaz
 * 2. GREEN - Testi gecen minimum kodu yaz
 * 3. REFACTOR - Kodu iyilestir (testler hala gecmeli)
 *
 * TDD Avantajlari:
 * - Daha iyi tasarim (test edilebilir kod = iyi tasarim)
 * - Daha az bug
 * - Dokumantasyon (testler kodun nasil kullanilacagini gosterir)
 * - Guvenceli refactoring
 */

/*
 * @ExtendWith(MockitoExtension.class)
 * ====================================
 * JUnit 5 ile Mockito entegrasyonunu saglar.
 * @Mock ve @InjectMocks annotation'larinin calismasi icin SART!
 *
 * JUnit 4'te @RunWith(MockitoJUnitRunner.class) kullanilirdi.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AccountService Unit Tests")
class AccountServiceTest {

    /*
     * @Mock
     * ======
     * Bu field icin sahte (mock) bir nesne olusturur.
     * Gercek repository yerine mock kullanilir.
     *
     * Mock ne yapar?
     * - Metodlar varsayilan deger doner (null, 0, false, vb.)
     * - when().thenReturn() ile davranis tanimlayabiliriz
     * - verify() ile metodun cagrilip cagrilmadigini kontrol edebiliriz
     */
    @Mock
    private AccountRepository accountRepository;

    /*
     * @InjectMocks
     * =============
     * Test edilen sinifin instance'ini olusturur ve
     * @Mock ile isaretli nesneleri enjekte eder.
     *
     * Bu sayede AccountService'in constructor'ina mock repository gecer.
     */
    @InjectMocks
    private AccountService accountService;

    // Test verileri
    private Account testAccount;
    private CreateAccountRequest createRequest;

    /*
     * @BeforeEach
     * ============
     * Her test metodundan ONCE calisir.
     * Test verilerini hazirlamak icin kullanilir.
     *
     * Diger lifecycle annotation'lari:
     * - @BeforeAll  : Tum testlerden once (static)
     * - @AfterEach  : Her testten sonra
     * - @AfterAll   : Tum testlerden sonra (static)
     */
    @BeforeEach
    void setUp() {
        // Test icin ornek hesap olustur
        testAccount = Account.builder()
                .id(1L)
                .accountNumber("TR1234567890123456")
                .holderName("Test User")
                .balance(new BigDecimal("1000.00"))
                .accountType(AccountType.CHECKING)
                .status(AccountStatus.ACTIVE)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        // Test icin hesap olusturma istegi
        createRequest = CreateAccountRequest.builder()
                .holderName("New User")
                .accountType(AccountType.SAVINGS)
                .initialBalance(new BigDecimal("500.00"))
                .build();
    }

    /*
     * @Nested
     * ========
     * Test siniflarini gruplamak icin kullanilir.
     * Testleri organize eder ve okunurlugu arttirir.
     *
     * Ornek:
     * AccountServiceTest
     *   └── GetAccountById
     *       ├── should return account when exists
     *       └── should throw exception when not found
     */
    @Nested
    @DisplayName("getAccountById Tests")
    class GetAccountByIdTests {

        /*
         * @Test
         * ======
         * Bu metodun bir test metodu oldugunu belirtir.
         *
         * @DisplayName
         * =============
         * Test raporlarinda gorunecek aciklayici isim.
         * Metodun ne test ettigini aciklar.
         */
        @Test
        @DisplayName("Should return account when account exists")
        void shouldReturnAccountWhenExists() {
            /*
             * GIVEN - WHEN - THEN PATTERN
             * ============================
             * Test metodlarini yapilandirmak icin populer bir pattern:
             *
             * GIVEN (Arrange): Test icin on kosullari hazirla
             * WHEN (Act): Test edilen metodu cagir
             * THEN (Assert): Sonuclari dogrula
             */

            // GIVEN - Mock repository'nin davranisini tanimla
            /*
             * when().thenReturn() NASIL CALISIR?
             * ===================================
             * Mock nesnenin belirli bir metod cagrisinda ne donecegini tanimlar.
             *
             * when(repository.findById(1L)).thenReturn(Optional.of(account))
             * "repository.findById(1L) cagrilirsa, Optional.of(account) don"
             */
            when(accountRepository.findById(1L)).thenReturn(Optional.of(testAccount));

            // WHEN - Test edilen metodu cagir
            AccountDTO result = accountService.getAccountById(1L);

            // THEN - Sonuclari dogrula
            /*
             * ASSERTJ ASSERTIONS
             * ===================
             * AssertJ, akici (fluent) bir API ile assertion yapmamizi saglar.
             *
             * assertThat(result).isNotNull()
             *                   .extracting(AccountDTO::getId)
             *                   .isEqualTo(1L);
             *
             * JUnit assertions'a gore daha okunabilir:
             * - assertThat(x).isEqualTo(y)  vs  assertEquals(y, x)
             * - assertThat(x).isNull()      vs  assertNull(x)
             * - assertThat(list).hasSize(3) vs  assertEquals(3, list.size())
             */
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getAccountNumber()).isEqualTo("TR1234567890123456");
            assertThat(result.getHolderName()).isEqualTo("Test User");
            assertThat(result.getBalance()).isEqualByComparingTo(new BigDecimal("1000.00"));

            /*
             * VERIFY
             * =======
             * Mock metodun cagrilip cagrilmadigini dogrular.
             *
             * verify(mock).method()           - Bir kez cagrildi mi?
             * verify(mock, times(2)).method() - 2 kez cagrildi mi?
             * verify(mock, never()).method()  - Hic cagrilmadi mi?
             * verify(mock, atLeast(1)).method() - En az 1 kez cagrildi mi?
             */
            verify(accountRepository, times(1)).findById(1L);
        }

        @Test
        @DisplayName("Should throw AccountNotFoundException when account does not exist")
        void shouldThrowExceptionWhenNotFound() {
            // GIVEN
            when(accountRepository.findById(99L)).thenReturn(Optional.empty());

            // WHEN & THEN
            /*
             * EXCEPTION TESTING
             * ==================
             * Metodun belirli bir exception firlatmasini test etmek icin.
             *
             * AssertJ ile:
             * assertThatThrownBy(() -> method())
             *     .isInstanceOf(ExceptionClass.class)
             *     .hasMessage("expected message");
             *
             * JUnit 5 ile:
             * assertThrows(ExceptionClass.class, () -> method());
             */
            assertThatThrownBy(() -> accountService.getAccountById(99L))
                    .isInstanceOf(AccountNotFoundException.class)
                    .hasMessageContaining("99");
        }
    }

    @Nested
    @DisplayName("createAccount Tests")
    class CreateAccountTests {

        @Test
        @DisplayName("Should create account successfully")
        void shouldCreateAccountSuccessfully() {
            // GIVEN
            /*
             * any() MATCHERS
             * ===============
             * Mockito argument matchers, herhangi bir deger icin esleme yapar.
             *
             * any()         - Herhangi bir nesne
             * anyLong()     - Herhangi bir long
             * anyString()   - Herhangi bir string
             * eq(value)     - Belirli bir deger
             * argThat(pred) - Custom predicate ile esleme
             *
             * DIKKAT: Bir metodda matcher kullaniyorsaniz,
             * tum argumentler matcher olmali!
             *
             * YANLIS: when(repo.find(1L, anyString()))
             * DOGRU:  when(repo.find(eq(1L), anyString()))
             */
            when(accountRepository.existsByAccountNumber(anyString())).thenReturn(false);
            when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> {
                Account saved = invocation.getArgument(0);
                saved.setId(1L);
                saved.setCreatedAt(LocalDateTime.now());
                saved.setUpdatedAt(LocalDateTime.now());
                return saved;
            });

            // WHEN
            AccountDTO result = accountService.createAccount(createRequest);

            // THEN
            assertThat(result).isNotNull();
            assertThat(result.getHolderName()).isEqualTo("New User");
            assertThat(result.getAccountType()).isEqualTo(AccountType.SAVINGS);
            assertThat(result.getBalance()).isEqualByComparingTo(new BigDecimal("500.00"));
            assertThat(result.getStatus()).isEqualTo(AccountStatus.ACTIVE);

            // Hesap numarasinin TR ile basladigini ve 18 karakter oldugunu kontrol et
            assertThat(result.getAccountNumber())
                    .startsWith("TR")
                    .hasSize(18);

            verify(accountRepository).existsByAccountNumber(anyString());
            verify(accountRepository).save(any(Account.class));
        }
    }

    @Nested
    @DisplayName("deposit Tests")
    class DepositTests {

        @Test
        @DisplayName("Should deposit money successfully")
        void shouldDepositMoneySuccessfully() {
            // GIVEN
            BigDecimal depositAmount = new BigDecimal("500.00");
            BigDecimal expectedBalance = new BigDecimal("1500.00");

            when(accountRepository.findById(1L)).thenReturn(Optional.of(testAccount));
            when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

            // WHEN
            AccountDTO result = accountService.deposit(1L, depositAmount);

            // THEN
            assertThat(result.getBalance()).isEqualByComparingTo(expectedBalance);
            verify(accountRepository).save(any(Account.class));
        }

        @Test
        @DisplayName("Should throw exception for negative amount")
        void shouldThrowExceptionForNegativeAmount() {
            // GIVEN
            BigDecimal negativeAmount = new BigDecimal("-100.00");

            // WHEN & THEN
            assertThatThrownBy(() -> accountService.deposit(1L, negativeAmount))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("pozitif");
        }

        @Test
        @DisplayName("Should throw exception for inactive account")
        void shouldThrowExceptionForInactiveAccount() {
            // GIVEN
            testAccount.setStatus(AccountStatus.FROZEN);
            when(accountRepository.findById(1L)).thenReturn(Optional.of(testAccount));

            // WHEN & THEN
            assertThatThrownBy(() -> accountService.deposit(1L, new BigDecimal("100.00")))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Aktif olmayan");
        }
    }

    @Nested
    @DisplayName("withdraw Tests")
    class WithdrawTests {

        @Test
        @DisplayName("Should withdraw money successfully")
        void shouldWithdrawMoneySuccessfully() {
            // GIVEN
            BigDecimal withdrawAmount = new BigDecimal("300.00");
            BigDecimal expectedBalance = new BigDecimal("700.00");

            when(accountRepository.findById(1L)).thenReturn(Optional.of(testAccount));
            when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

            // WHEN
            AccountDTO result = accountService.withdraw(1L, withdrawAmount);

            // THEN
            assertThat(result.getBalance()).isEqualByComparingTo(expectedBalance);
        }

        @Test
        @DisplayName("Should throw exception for insufficient balance")
        void shouldThrowExceptionForInsufficientBalance() {
            // GIVEN
            BigDecimal largeAmount = new BigDecimal("5000.00");  // Bakiye 1000
            when(accountRepository.findById(1L)).thenReturn(Optional.of(testAccount));

            // WHEN & THEN
            assertThatThrownBy(() -> accountService.withdraw(1L, largeAmount))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Yetersiz bakiye");
        }
    }

    @Nested
    @DisplayName("getAllAccounts Tests")
    class GetAllAccountsTests {

        @Test
        @DisplayName("Should return all accounts")
        void shouldReturnAllAccounts() {
            // GIVEN
            Account secondAccount = Account.builder()
                    .id(2L)
                    .accountNumber("TR9876543210987654")
                    .holderName("Another User")
                    .balance(new BigDecimal("2000.00"))
                    .accountType(AccountType.SAVINGS)
                    .status(AccountStatus.ACTIVE)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();

            when(accountRepository.findAll()).thenReturn(Arrays.asList(testAccount, secondAccount));

            // WHEN
            List<AccountDTO> results = accountService.getAllAccounts();

            // THEN
            assertThat(results)
                    .hasSize(2)
                    .extracting(AccountDTO::getHolderName)
                    .containsExactly("Test User", "Another User");
        }

        @Test
        @DisplayName("Should return empty list when no accounts")
        void shouldReturnEmptyListWhenNoAccounts() {
            // GIVEN
            when(accountRepository.findAll()).thenReturn(List.of());

            // WHEN
            List<AccountDTO> results = accountService.getAllAccounts();

            // THEN
            assertThat(results).isEmpty();
        }
    }

    /*
     * ╔══════════════════════════════════════════════════════════════════════════╗
     * ║                     TEST BEST PRACTICES                                   ║
     * ╠══════════════════════════════════════════════════════════════════════════╣
     * ║ 1. Test metodlari aciklayici isimler tasimali (should...when...)         ║
     * ║ 2. Her test tek bir seyi test etmeli (Single Responsibility)             ║
     * ║ 3. Testler birbirinden bagimsiz olmali                                   ║
     * ║ 4. Given-When-Then yapisini kullanin                                     ║
     * ║ 5. Magic number/string kullanmayin, sabitleri tanimlayin                 ║
     * ║ 6. Edge case'leri test edin (null, empty, max values)                    ║
     * ║ 7. Assertion mesajlari aciklayici olmali                                 ║
     * ╚══════════════════════════════════════════════════════════════════════════╝
     */
}
