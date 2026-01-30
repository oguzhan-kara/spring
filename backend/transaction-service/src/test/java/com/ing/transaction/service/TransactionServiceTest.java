package com.ing.transaction.service;

import com.ing.transaction.client.AccountClient;
import com.ing.transaction.dto.AccountDTO;
import com.ing.transaction.dto.TransferRequest;
import com.ing.transaction.entity.Transaction;
import com.ing.transaction.entity.Transaction.TransactionStatus;
import com.ing.transaction.repository.TransactionRepository;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                    TRANSACTION SERVICE UNIT TESTS                             ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ TransactionService'in is mantigi unit test'leri.                             ║
 * ║ Feign Client, RabbitMQ ve Kafka mock'lanir.                                  ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * MICROSERVICE TEST STRATEJISI
 * ============================
 *
 * Microservice'lerde test stratejisi onemlidir:
 *
 * 1. UNIT TEST (Bu dosya):
 *    - Service, Repository izole test
 *    - Harici servisler mock'lanir (Feign, RabbitMQ, Kafka)
 *    - Hizli calisir
 *
 * 2. CONTRACT TEST:
 *    - Servisler arasi API sozlesmesini test eder
 *    - Spring Cloud Contract veya Pact kullanilir
 *    - Provider ve Consumer tarafli
 *
 * 3. INTEGRATION TEST:
 *    - Gercek veritabani (H2 veya Testcontainers)
 *    - WireMock ile harici servis simulasyonu
 *    - Daha kapsamli ama daha yavas
 *
 * 4. E2E TEST:
 *    - Tum servisler birlikte
 *    - Docker Compose ile
 *    - En yavas, en kapsamli
 *
 * FEIGN CLIENT TEST
 * =================
 *
 * Feign Client'i test ederken iki yaklasim var:
 *
 * 1. MOCK (Bu dosya):
 *    - @Mock ile Feign interface'ini mock'la
 *    - Hizli, izole
 *    - Network hatalarini simule edebilirsin
 *
 * 2. WIREMOCK:
 *    - Gercek HTTP cagrilari simule et
 *    - Daha gercekci
 *    - HTTP detaylarini test edebilirsin
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TransactionService Unit Tests")
class TransactionServiceTest {

    /**
     * Mock Dependencies
     * =================
     *
     * TransactionService'in tum bagimliliklari mock'lanir:
     * - AccountClient: Hesap islemleri (Feign)
     * - TransactionRepository: Veritabani islemleri
     * - RabbitTemplate: Bildirim mesajlari
     * - KafkaProducerService: Event log
     */
    @Mock
    private AccountClient accountClient;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Mock
    private KafkaProducerService kafkaProducerService;

    @InjectMocks
    private TransactionService transactionService;

    /**
     * @Captor
     * =======
     * Argument captor, mock metodlara gonderilen argumentlari yakalar.
     * Gonderilen degerleri daha sonra dogrulayabiliriz.
     *
     * Kullanim:
     * verify(mock).method(captor.capture());
     * Transaction captured = captor.getValue();
     */
    @Captor
    private ArgumentCaptor<Transaction> transactionCaptor;

    // Test verileri
    private TransferRequest transferRequest;
    private AccountDTO fromAccount;
    private AccountDTO toAccount;
    private Transaction pendingTransaction;

    @BeforeEach
    void setUp() {
        // Transfer istegi
        transferRequest = TransferRequest.builder()
                .fromAccountId(1L)
                .toAccountId(2L)
                .amount(new BigDecimal("500.00"))
                .description("Test transfer")
                .build();

        // Kaynak hesap
        fromAccount = AccountDTO.builder()
                .id(1L)
                .accountNumber("TR1111111111111111")
                .holderName("Gonderen")
                .balance(new BigDecimal("1000.00"))
                .build();

        // Hedef hesap
        toAccount = AccountDTO.builder()
                .id(2L)
                .accountNumber("TR2222222222222222")
                .holderName("Alici")
                .balance(new BigDecimal("500.00"))
                .build();

        // Bekleyen transaction
        pendingTransaction = Transaction.builder()
                .id(1L)
                .fromAccountId(1L)
                .toAccountId(2L)
                .amount(new BigDecimal("500.00"))
                .description("Test transfer")
                .status(TransactionStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Nested
    @DisplayName("transfer() Tests")
    class TransferTests {

        @Test
        @DisplayName("Should complete transfer successfully")
        void shouldCompleteTransferSuccessfully() {
            // GIVEN
            /**
             * MOCK DAVRANIŞ TANIMLAMA
             * =======================
             *
             * thenAnswer() vs thenReturn():
             *
             * thenReturn(value):
             *   - Her zaman ayni degeri doner
             *   - Basit durumlar icin
             *
             * thenAnswer(invocation -> ...):
             *   - Dinamik deger donebilir
             *   - Argumanlari kullanabilir
             *   - Karmasik durumlar icin
             */
            when(transactionRepository.save(any(Transaction.class)))
                    .thenAnswer(invocation -> {
                        Transaction t = invocation.getArgument(0);
                        if (t.getId() == null) {
                            t.setId(1L);
                        }
                        return t;
                    });

            // Feign Client mock'lari
            when(accountClient.withdraw(eq(1L), eq(new BigDecimal("500.00"))))
                    .thenReturn(AccountDTO.builder()
                            .id(1L)
                            .holderName("Gonderen")
                            .balance(new BigDecimal("500.00"))  // 1000 - 500
                            .build());

            when(accountClient.deposit(eq(2L), eq(new BigDecimal("500.00"))))
                    .thenReturn(AccountDTO.builder()
                            .id(2L)
                            .holderName("Alici")
                            .balance(new BigDecimal("1000.00"))  // 500 + 500
                            .build());

            // WHEN
            Transaction result = transactionService.transfer(transferRequest);

            // THEN
            assertThat(result).isNotNull();
            assertThat(result.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
            assertThat(result.getFromAccountId()).isEqualTo(1L);
            assertThat(result.getToAccountId()).isEqualTo(2L);
            assertThat(result.getAmount()).isEqualByComparingTo(new BigDecimal("500.00"));
            assertThat(result.getCompletedAt()).isNotNull();
            assertThat(result.getErrorMessage()).isNull();

            // Verify - Tum metodlarin dogru sirada cagrildigini kontrol et
            /**
             * InOrder VERIFICATION
             * ====================
             *
             * Metodlarin belirli bir sirada cagrildigini dogrulamak icin:
             *
             * InOrder inOrder = inOrder(mock1, mock2);
             * inOrder.verify(mock1).methodA();
             * inOrder.verify(mock2).methodB();
             */
            verify(transactionRepository, times(2)).save(any(Transaction.class));
            verify(accountClient).withdraw(1L, new BigDecimal("500.00"));
            verify(accountClient).deposit(2L, new BigDecimal("500.00"));
            verify(rabbitTemplate).convertAndSend(
                    eq("banking.exchange"),
                    eq("transfer.completed"),
                    any(Map.class)
            );
            verify(kafkaProducerService).sendTransferEvent(
                    eq(1L),
                    eq(1L),
                    eq(2L),
                    eq(new BigDecimal("500.00"))
            );
        }

        @Test
        @DisplayName("Should mark transaction as FAILED when source account not found")
        void shouldFailWhenSourceAccountNotFound() {
            // GIVEN
            when(transactionRepository.save(any(Transaction.class)))
                    .thenAnswer(invocation -> {
                        Transaction t = invocation.getArgument(0);
                        if (t.getId() == null) {
                            t.setId(1L);
                        }
                        return t;
                    });

            /**
             * FEIGN EXCEPTION SIMULASYONU
             * ===========================
             *
             * FeignException.NotFound olusturmak icin:
             * - Request nesnesi gerekli
             * - Content (response body) opsiyonel
             *
             * Bu, Account Service'in 404 donmesini simule eder.
             */
            Request request = Request.create(
                    Request.HttpMethod.POST,
                    "http://account-service/api/accounts/1/withdraw",
                    Collections.emptyMap(),
                    null,
                    new RequestTemplate()
            );

            when(accountClient.withdraw(eq(1L), any(BigDecimal.class)))
                    .thenThrow(new FeignException.NotFound(
                            "Account not found",
                            request,
                            "Hesap bulunamadi: 1".getBytes(StandardCharsets.UTF_8),
                            Collections.emptyMap()
                    ));

            // WHEN
            Transaction result = transactionService.transfer(transferRequest);

            // THEN
            assertThat(result.getStatus()).isEqualTo(TransactionStatus.FAILED);
            assertThat(result.getErrorMessage()).contains("Hesap bulunamadi");
            assertThat(result.getCompletedAt()).isNotNull();

            // Deposit cagrilmamali
            verify(accountClient, never()).deposit(anyLong(), any(BigDecimal.class));
            // RabbitMQ'ya event gonderilmemeli
            verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any());
        }

        @Test
        @DisplayName("Should mark transaction as FAILED for insufficient balance")
        void shouldFailForInsufficientBalance() {
            // GIVEN
            when(transactionRepository.save(any(Transaction.class)))
                    .thenAnswer(invocation -> {
                        Transaction t = invocation.getArgument(0);
                        if (t.getId() == null) {
                            t.setId(1L);
                        }
                        return t;
                    });

            Request request = Request.create(
                    Request.HttpMethod.POST,
                    "http://account-service/api/accounts/1/withdraw",
                    Collections.emptyMap(),
                    null,
                    new RequestTemplate()
            );

            when(accountClient.withdraw(eq(1L), any(BigDecimal.class)))
                    .thenThrow(new FeignException.BadRequest(
                            "Insufficient balance",
                            request,
                            "Yetersiz bakiye".getBytes(StandardCharsets.UTF_8),
                            Collections.emptyMap()
                    ));

            // WHEN
            Transaction result = transactionService.transfer(transferRequest);

            // THEN
            assertThat(result.getStatus()).isEqualTo(TransactionStatus.FAILED);
            assertThat(result.getErrorMessage()).contains("Islem reddedildi");
        }

        @Test
        @DisplayName("Should handle deposit failure after successful withdrawal (rollback scenario)")
        void shouldHandleDepositFailureAfterWithdrawal() {
            // GIVEN
            /**
             * ROLLBACK SENARYOSU
             * ==================
             *
             * Bu senaryo onemli: Para cekildikten sonra yatirma basarisiz olursa?
             *
             * Ideal durumda:
             * 1. Para kaynak hesaptan cekilir (basarili)
             * 2. Para hedef hesaba yatirilir (BASARISIZ)
             * 3. Compensating transaction: Para kaynak hesaba geri yatir
             *
             * Bu projede basitlik icin SAGA pattern kullanmiyoruz,
             * ama gercek projede kullanilmali!
             */
            when(transactionRepository.save(any(Transaction.class)))
                    .thenAnswer(invocation -> {
                        Transaction t = invocation.getArgument(0);
                        if (t.getId() == null) {
                            t.setId(1L);
                        }
                        return t;
                    });

            // Withdraw basarili
            when(accountClient.withdraw(eq(1L), any(BigDecimal.class)))
                    .thenReturn(fromAccount);

            // Deposit basarisiz
            Request request = Request.create(
                    Request.HttpMethod.POST,
                    "http://account-service/api/accounts/2/deposit",
                    Collections.emptyMap(),
                    null,
                    new RequestTemplate()
            );

            when(accountClient.deposit(eq(2L), any(BigDecimal.class)))
                    .thenThrow(new FeignException.NotFound(
                            "Account not found",
                            request,
                            "Hedef hesap bulunamadi".getBytes(StandardCharsets.UTF_8),
                            Collections.emptyMap()
                    ));

            // WHEN
            Transaction result = transactionService.transfer(transferRequest);

            // THEN
            assertThat(result.getStatus()).isEqualTo(TransactionStatus.FAILED);
            assertThat(result.getErrorMessage()).contains("Hesap bulunamadi");

            // RabbitMQ'ya event gonderilmemeli (basarisiz transfer)
            verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any());
        }

        @Test
        @DisplayName("Should handle service timeout gracefully")
        void shouldHandleServiceTimeout() {
            // GIVEN
            when(transactionRepository.save(any(Transaction.class)))
                    .thenAnswer(invocation -> {
                        Transaction t = invocation.getArgument(0);
                        if (t.getId() == null) {
                            t.setId(1L);
                        }
                        return t;
                    });

            // Timeout simulasyonu
            Request request = Request.create(
                    Request.HttpMethod.POST,
                    "http://account-service/api/accounts/1/withdraw",
                    Collections.emptyMap(),
                    null,
                    new RequestTemplate()
            );

            when(accountClient.withdraw(eq(1L), any(BigDecimal.class)))
                    .thenThrow(new FeignException.InternalServerError(
                            "Read timed out",
                            request,
                            "Service unavailable".getBytes(StandardCharsets.UTF_8),
                            Collections.emptyMap()
                    ));

            // WHEN
            Transaction result = transactionService.transfer(transferRequest);

            // THEN
            assertThat(result.getStatus()).isEqualTo(TransactionStatus.FAILED);
            assertThat(result.getErrorMessage()).contains("Servis hatasi");
        }

        @Test
        @DisplayName("Should continue even if RabbitMQ fails")
        void shouldContinueEvenIfRabbitMQFails() {
            // GIVEN
            when(transactionRepository.save(any(Transaction.class)))
                    .thenAnswer(invocation -> {
                        Transaction t = invocation.getArgument(0);
                        if (t.getId() == null) {
                            t.setId(1L);
                        }
                        return t;
                    });

            when(accountClient.withdraw(eq(1L), any(BigDecimal.class)))
                    .thenReturn(AccountDTO.builder()
                            .id(1L)
                            .holderName("Gonderen")
                            .balance(new BigDecimal("500.00"))
                            .build());

            when(accountClient.deposit(eq(2L), any(BigDecimal.class)))
                    .thenReturn(AccountDTO.builder()
                            .id(2L)
                            .holderName("Alici")
                            .balance(new BigDecimal("1000.00"))
                            .build());

            // RabbitMQ exception firlat
            doThrow(new RuntimeException("RabbitMQ connection failed"))
                    .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Map.class));

            // WHEN
            Transaction result = transactionService.transfer(transferRequest);

            // THEN
            /**
             * EVENTUAL CONSISTENCY
             * ====================
             *
             * Transfer basarili olsa bile RabbitMQ'ya mesaj gonderilemeyebilir.
             * Bu durumda:
             * - Transfer COMPLETED olarak isaretlenir
             * - Bildirim sonra gonderilir (retry, outbox pattern)
             *
             * Neden basarili sayilir?
             * - Para transferi asil is
             * - Bildirim ikincil (nice to have)
             * - Bildirim kaybolsa bile para transferi gerceklesir
             */
            assertThat(result.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
        }

        @Test
        @DisplayName("Should capture and verify saved transaction details")
        void shouldCaptureAndVerifySavedTransaction() {
            // GIVEN
            when(transactionRepository.save(transactionCaptor.capture()))
                    .thenAnswer(invocation -> {
                        Transaction t = invocation.getArgument(0);
                        if (t.getId() == null) {
                            t.setId(1L);
                        }
                        return t;
                    });

            when(accountClient.withdraw(anyLong(), any(BigDecimal.class)))
                    .thenReturn(fromAccount);
            when(accountClient.deposit(anyLong(), any(BigDecimal.class)))
                    .thenReturn(toAccount);

            // WHEN
            transactionService.transfer(transferRequest);

            // THEN
            /**
             * ARGUMENT CAPTOR KULLANIMI
             * =========================
             *
             * captor.getAllValues(): Tum yakalanan degerleri liste olarak al
             * captor.getValue(): Son yakalanan degeri al
             *
             * Bu testte iki kez save() cagriliyor:
             * 1. Ilk save: PENDING status ile
             * 2. Ikinci save: COMPLETED status ile
             */
            List<Transaction> savedTransactions = transactionCaptor.getAllValues();
            assertThat(savedTransactions).hasSize(2);

            // Ilk save - PENDING
            Transaction firstSave = savedTransactions.get(0);
            assertThat(firstSave.getStatus()).isEqualTo(TransactionStatus.PENDING);
            assertThat(firstSave.getFromAccountId()).isEqualTo(1L);
            assertThat(firstSave.getToAccountId()).isEqualTo(2L);
            assertThat(firstSave.getAmount()).isEqualByComparingTo(new BigDecimal("500.00"));

            // Ikinci save - COMPLETED
            Transaction secondSave = savedTransactions.get(1);
            assertThat(secondSave.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
            assertThat(secondSave.getCompletedAt()).isNotNull();
        }
    }

    @Nested
    @DisplayName("getTransactionsByAccount() Tests")
    class GetTransactionsByAccountTests {

        @Test
        @DisplayName("Should return transactions for account")
        void shouldReturnTransactionsForAccount() {
            // GIVEN
            List<Transaction> transactions = List.of(
                    Transaction.builder()
                            .id(1L)
                            .fromAccountId(1L)
                            .toAccountId(2L)
                            .amount(new BigDecimal("100.00"))
                            .status(TransactionStatus.COMPLETED)
                            .build(),
                    Transaction.builder()
                            .id(2L)
                            .fromAccountId(3L)
                            .toAccountId(1L)
                            .amount(new BigDecimal("200.00"))
                            .status(TransactionStatus.COMPLETED)
                            .build()
            );

            when(transactionRepository.findByFromAccountIdOrToAccountId(1L, 1L))
                    .thenReturn(transactions);

            // WHEN
            List<Transaction> result = transactionService.getTransactionsByAccount(1L);

            // THEN
            assertThat(result).hasSize(2);
            assertThat(result).extracting(Transaction::getId)
                    .containsExactly(1L, 2L);

            verify(transactionRepository).findByFromAccountIdOrToAccountId(1L, 1L);
        }

        @Test
        @DisplayName("Should return empty list when no transactions")
        void shouldReturnEmptyListWhenNoTransactions() {
            // GIVEN
            when(transactionRepository.findByFromAccountIdOrToAccountId(99L, 99L))
                    .thenReturn(List.of());

            // WHEN
            List<Transaction> result = transactionService.getTransactionsByAccount(99L);

            // THEN
            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("getTransaction() Tests")
    class GetTransactionTests {

        @Test
        @DisplayName("Should return transaction by ID")
        void shouldReturnTransactionById() {
            // GIVEN
            Transaction transaction = Transaction.builder()
                    .id(1L)
                    .fromAccountId(1L)
                    .toAccountId(2L)
                    .amount(new BigDecimal("500.00"))
                    .status(TransactionStatus.COMPLETED)
                    .build();

            when(transactionRepository.findById(1L))
                    .thenReturn(Optional.of(transaction));

            // WHEN
            Transaction result = transactionService.getTransaction(1L);

            // THEN
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(1L);
        }

        @Test
        @DisplayName("Should throw exception when transaction not found")
        void shouldThrowExceptionWhenNotFound() {
            // GIVEN
            when(transactionRepository.findById(99L))
                    .thenReturn(Optional.empty());

            // WHEN & THEN
            assertThatThrownBy(() -> transactionService.getTransaction(99L))
                    .isInstanceOf(RuntimeException.class)
                    .hasMessageContaining("99");
        }
    }

    @Nested
    @DisplayName("getAllTransactions() Tests")
    class GetAllTransactionsTests {

        @Test
        @DisplayName("Should return all transactions")
        void shouldReturnAllTransactions() {
            // GIVEN
            List<Transaction> transactions = List.of(
                    Transaction.builder().id(1L).status(TransactionStatus.COMPLETED).build(),
                    Transaction.builder().id(2L).status(TransactionStatus.PENDING).build(),
                    Transaction.builder().id(3L).status(TransactionStatus.FAILED).build()
            );

            when(transactionRepository.findAll()).thenReturn(transactions);

            // WHEN
            List<Transaction> result = transactionService.getAllTransactions();

            // THEN
            assertThat(result).hasSize(3);
            assertThat(result).extracting(Transaction::getStatus)
                    .containsExactly(
                            TransactionStatus.COMPLETED,
                            TransactionStatus.PENDING,
                            TransactionStatus.FAILED
                    );
        }
    }

    /**
     * ╔══════════════════════════════════════════════════════════════════════════════╗
     * ║                    MICROSERVICE TEST BEST PRACTICES                          ║
     * ╠══════════════════════════════════════════════════════════════════════════════╣
     * ║ 1. Harici servisleri (Feign) her zaman mock'la                               ║
     * ║ 2. Message broker'lari (RabbitMQ, Kafka) mock'la                             ║
     * ║ 3. Hata senaryolarini test et (timeout, 404, 500)                            ║
     * ║ 4. Partial failure senaryolarini test et (withdraw OK, deposit FAIL)         ║
     * ║ 5. Idempotency test et (ayni istek iki kez gelirse ne olur?)                 ║
     * ║ 6. Retry mekanizmasini test et                                               ║
     * ║ 7. Circuit breaker davranisini test et                                       ║
     * ╚══════════════════════════════════════════════════════════════════════════════╝
     */
}
