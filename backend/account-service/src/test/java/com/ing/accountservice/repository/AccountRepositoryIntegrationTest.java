package com.ing.accountservice.repository;

import com.ing.accountservice.entity.Account;
import com.ing.accountservice.entity.Account.AccountStatus;
import com.ing.accountservice.entity.Account.AccountType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                    REPOSITORY INTEGRATION TEST NEDIR?                         ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Repository katmanini gercek veritabani ile test eder.                        ║
 * ║ JPA query'lerinin dogru calistigini dogrular.                                ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * @DataJpaTest NEDIR?
 * ===================
 *
 * JPA repository'lerini test etmek icin ozel bir annotation.
 *
 * NE YUKLER?
 * - JPA repository'ler
 * - Hibernate/JPA configuration
 * - In-memory veritabani (H2)
 * - TestEntityManager
 *
 * NE YUKLEMEZ?
 * - @Controller, @Service
 * - Web katmani
 * - Security configuration
 *
 * ONEMLI OZELLIKLER:
 * - Her test transactional (otomatik rollback)
 * - H2 in-memory veritabani kullanir
 * - Cok hizli calisir
 *
 * UNIT TEST vs INTEGRATION TEST
 * =============================
 *
 * Unit Test (Repository icin pek kullanilmaz):
 * - Repository mock'lanir
 * - JPA query'leri TEST EDILMEZ
 * - Sadece cagrilip cagrilmadigini kontrol eder
 *
 * Integration Test (BU DOSYA):
 * - Gercek H2 veritabani kullanilir
 * - JPA query'leri TEST EDILIR
 * - Custom query'ler, derived query'ler test edilir
 *
 * NEDEN INTEGRATION TEST?
 * =======================
 *
 * Repository'ler veritabani ile iletisim kurar.
 * Bu yuzden gercek veritabani olmadan dogru test edilemez.
 *
 * Ornekler:
 * - findByAccountNumber() dogru calisiyor mu?
 * - @Query annotasyonlu custom query dogru mu?
 * - OneToMany iliskiler dogru mu?
 */
@DataJpaTest
@ActiveProfiles("h2")  // H2 profili kullan (application-h2.yml)
@DisplayName("AccountRepository Integration Tests")
class AccountRepositoryIntegrationTest {

    /**
     * TestEntityManager
     * =================
     *
     * Test ortami icin ozel EntityManager.
     * Standard EntityManager'dan farki:
     * - persist() yerine persistAndFlush() (hemen DB'ye yaz)
     * - Test icin optimize edilmis metodlar
     *
     * KULLANIM:
     * - Test verisi olusturmak icin (Given)
     * - Repository'nin bulabilecegi veri eklemek icin
     */
    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private AccountRepository accountRepository;

    private Account testAccount1;
    private Account testAccount2;

    @BeforeEach
    void setUp() {
        /**
         * TEST VERISI OLUSTURMA
         * =====================
         *
         * persistAndFlush():
         * 1. Entity'yi persist et (managed state)
         * 2. Hemen veritabanina yaz (flush)
         * 3. ID otomatik atanir
         *
         * Neden flush?
         * - Lazy flush olmadan bazi query'ler calismaz
         * - Test verisi hemen DB'de olmali
         */
        testAccount1 = Account.builder()
                .accountNumber("TR1111111111111111")
                .holderName("Ahmet Yilmaz")
                .balance(new BigDecimal("1000.00"))
                .accountType(AccountType.CHECKING)
                .status(AccountStatus.ACTIVE)
                .build();
        entityManager.persistAndFlush(testAccount1);

        testAccount2 = Account.builder()
                .accountNumber("TR2222222222222222")
                .holderName("Mehmet Demir")
                .balance(new BigDecimal("2500.00"))
                .accountType(AccountType.SAVINGS)
                .status(AccountStatus.ACTIVE)
                .build();
        entityManager.persistAndFlush(testAccount2);

        /**
         * PERSISTENCE CONTEXT TEMIZLEME
         * ==============================
         *
         * clear(): Persistence context'i temizler.
         *
         * Neden?
         * - Entity'ler "detached" state'e gecer
         * - Repository query'leri GERCEKTEN veritabanindan okur
         * - First-level cache'ten degil, DB'den gelir
         *
         * Bu olmadan:
         * - findById() cache'ten doner
         * - Query'nin dogru calisip calismadigini bilemezsiniz
         */
        entityManager.clear();
    }

    @Nested
    @DisplayName("findByAccountNumber Tests")
    class FindByAccountNumberTests {

        @Test
        @DisplayName("Should find account by account number")
        void shouldFindAccountByAccountNumber() {
            // WHEN
            Optional<Account> found = accountRepository
                    .findByAccountNumber("TR1111111111111111");

            // THEN
            assertThat(found).isPresent();
            assertThat(found.get().getHolderName()).isEqualTo("Ahmet Yilmaz");
            assertThat(found.get().getBalance())
                    .isEqualByComparingTo(new BigDecimal("1000.00"));
        }

        @Test
        @DisplayName("Should return empty when account number not found")
        void shouldReturnEmptyWhenNotFound() {
            // WHEN
            Optional<Account> found = accountRepository
                    .findByAccountNumber("TR9999999999999999");

            // THEN
            assertThat(found).isEmpty();
        }
    }

    @Nested
    @DisplayName("existsByAccountNumber Tests")
    class ExistsByAccountNumberTests {

        @Test
        @DisplayName("Should return true when account exists")
        void shouldReturnTrueWhenExists() {
            // WHEN
            boolean exists = accountRepository
                    .existsByAccountNumber("TR1111111111111111");

            // THEN
            assertThat(exists).isTrue();
        }

        @Test
        @DisplayName("Should return false when account does not exist")
        void shouldReturnFalseWhenNotExists() {
            // WHEN
            boolean exists = accountRepository
                    .existsByAccountNumber("TR9999999999999999");

            // THEN
            assertThat(exists).isFalse();
        }
    }

    @Nested
    @DisplayName("findByStatus Tests")
    class FindByStatusTests {

        @Test
        @DisplayName("Should find all active accounts")
        void shouldFindAllActiveAccounts() {
            // GIVEN - Bir de frozen hesap ekle
            Account frozenAccount = Account.builder()
                    .accountNumber("TR3333333333333333")
                    .holderName("Frozen User")
                    .balance(new BigDecimal("500.00"))
                    .accountType(AccountType.CHECKING)
                    .status(AccountStatus.FROZEN)
                    .build();
            entityManager.persistAndFlush(frozenAccount);
            entityManager.clear();

            // WHEN
            List<Account> activeAccounts = accountRepository
                    .findByStatus(AccountStatus.ACTIVE);

            // THEN
            assertThat(activeAccounts).hasSize(2);
            assertThat(activeAccounts)
                    .extracting(Account::getStatus)
                    .containsOnly(AccountStatus.ACTIVE);
        }

        @Test
        @DisplayName("Should return empty list when no accounts with status")
        void shouldReturnEmptyListWhenNoAccountsWithStatus() {
            // WHEN
            List<Account> closedAccounts = accountRepository
                    .findByStatus(AccountStatus.CLOSED);

            // THEN
            assertThat(closedAccounts).isEmpty();
        }
    }

    @Nested
    @DisplayName("findByAccountType Tests")
    class FindByAccountTypeTests {

        @Test
        @DisplayName("Should find accounts by type")
        void shouldFindAccountsByType() {
            // WHEN
            List<Account> savingsAccounts = accountRepository
                    .findByAccountType(AccountType.SAVINGS);

            // THEN
            assertThat(savingsAccounts).hasSize(1);
            assertThat(savingsAccounts.get(0).getHolderName())
                    .isEqualTo("Mehmet Demir");
        }
    }

    @Nested
    @DisplayName("findByHolderNameContainingIgnoreCase Tests")
    class FindByHolderNameTests {

        @Test
        @DisplayName("Should find accounts by partial name (case insensitive)")
        void shouldFindByPartialNameIgnoreCase() {
            // WHEN - Kucuk harfle ara
            List<Account> accounts = accountRepository
                    .findByHolderNameContainingIgnoreCase("ahmet");

            // THEN
            assertThat(accounts).hasSize(1);
            assertThat(accounts.get(0).getHolderName()).isEqualTo("Ahmet Yilmaz");
        }

        @Test
        @DisplayName("Should return multiple matches")
        void shouldReturnMultipleMatches() {
            // GIVEN - Ayni soyadla bir hesap daha ekle
            Account anotherYilmaz = Account.builder()
                    .accountNumber("TR4444444444444444")
                    .holderName("Ali Yilmaz")
                    .balance(new BigDecimal("3000.00"))
                    .accountType(AccountType.CHECKING)
                    .status(AccountStatus.ACTIVE)
                    .build();
            entityManager.persistAndFlush(anotherYilmaz);
            entityManager.clear();

            // WHEN
            List<Account> accounts = accountRepository
                    .findByHolderNameContainingIgnoreCase("yilmaz");

            // THEN
            assertThat(accounts).hasSize(2);
            assertThat(accounts)
                    .extracting(Account::getHolderName)
                    .containsExactlyInAnyOrder("Ahmet Yilmaz", "Ali Yilmaz");
        }
    }

    @Nested
    @DisplayName("CRUD Operations Tests")
    class CrudOperationsTests {

        @Test
        @DisplayName("Should save new account with auto-generated ID")
        void shouldSaveNewAccountWithAutoId() {
            // GIVEN
            Account newAccount = Account.builder()
                    .accountNumber("TR5555555555555555")
                    .holderName("Yeni Kullanici")
                    .balance(new BigDecimal("100.00"))
                    .accountType(AccountType.CHECKING)
                    .status(AccountStatus.ACTIVE)
                    .build();

            // WHEN
            Account saved = accountRepository.save(newAccount);

            // THEN
            /**
             * AUTO-GENERATED ID
             * =================
             *
             * @GeneratedValue(strategy = GenerationType.IDENTITY)
             * veritabani tarafindan otomatik ID atar.
             *
             * save() sonrasi entity'nin ID'si dolar.
             */
            assertThat(saved.getId()).isNotNull();
            assertThat(saved.getId()).isGreaterThan(0);
            assertThat(saved.getAccountNumber()).isEqualTo("TR5555555555555555");
        }

        @Test
        @DisplayName("Should update existing account")
        void shouldUpdateExistingAccount() {
            // GIVEN - Mevcut hesabi bul
            Account found = accountRepository.findById(testAccount1.getId()).orElseThrow();
            BigDecimal newBalance = new BigDecimal("1500.00");
            found.setBalance(newBalance);

            // WHEN
            Account updated = accountRepository.save(found);
            entityManager.flush();
            entityManager.clear();

            // THEN
            Account reloaded = accountRepository.findById(testAccount1.getId()).orElseThrow();
            assertThat(reloaded.getBalance()).isEqualByComparingTo(newBalance);
        }

        @Test
        @DisplayName("Should delete account")
        void shouldDeleteAccount() {
            // GIVEN
            Long accountId = testAccount1.getId();

            // WHEN
            accountRepository.deleteById(accountId);
            entityManager.flush();

            // THEN
            Optional<Account> found = accountRepository.findById(accountId);
            assertThat(found).isEmpty();
        }

        @Test
        @DisplayName("Should count all accounts")
        void shouldCountAllAccounts() {
            // WHEN
            long count = accountRepository.count();

            // THEN
            assertThat(count).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("Auditing Tests")
    class AuditingTests {

        @Test
        @DisplayName("Should auto-populate createdAt on persist")
        void shouldAutoPopulateCreatedAt() {
            // GIVEN
            Account newAccount = Account.builder()
                    .accountNumber("TR6666666666666666")
                    .holderName("Audit Test")
                    .balance(BigDecimal.ZERO)
                    .accountType(AccountType.CHECKING)
                    .status(AccountStatus.ACTIVE)
                    .build();

            // createdAt olmadan kaydet
            assertThat(newAccount.getCreatedAt()).isNull();

            // WHEN
            Account saved = accountRepository.save(newAccount);
            entityManager.flush();

            // THEN
            /**
             * @PrePersist CALLBACK
             * ====================
             *
             * Entity persist edilmeden once calisir.
             * createdAt ve updatedAt otomatik atanir.
             *
             * Account entity'sinde:
             * @PrePersist
             * protected void onCreate() {
             *     this.createdAt = LocalDateTime.now();
             *     this.updatedAt = LocalDateTime.now();
             * }
             */
            assertThat(saved.getCreatedAt()).isNotNull();
            assertThat(saved.getUpdatedAt()).isNotNull();
        }
    }

    /**
     * ╔══════════════════════════════════════════════════════════════════════════════╗
     * ║                REPOSITORY TEST BEST PRACTICES                                ║
     * ╠══════════════════════════════════════════════════════════════════════════════╣
     * ║ 1. @DataJpaTest kullan (hizli, izole)                                        ║
     * ║ 2. TestEntityManager ile test verisi olustur                                 ║
     * ║ 3. entityManager.clear() ile cache temizle                                   ║
     * ║ 4. Custom query'leri test et (derived, @Query)                               ║
     * ║ 5. Edge case'leri test et (empty result, null values)                        ║
     * ║ 6. @ActiveProfiles ile test profili kullan                                   ║
     * ║ 7. Transactional rollback sayesinde test verisi temizlenir                   ║
     * ╚══════════════════════════════════════════════════════════════════════════════╝
     */
}
