package com.ing.accountservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ing.accountservice.dto.AccountDTO;
import com.ing.accountservice.dto.CreateAccountRequest;
import com.ing.accountservice.entity.Account.AccountStatus;
import com.ing.accountservice.entity.Account.AccountType;
import com.ing.accountservice.exception.AccountNotFoundException;
import com.ing.accountservice.service.AccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                       CONTROLLER TEST NEDIR?                                  ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Controller layer'ini izole olarak test eder.                                 ║
 * ║ Web katmani davranislarini (HTTP, JSON) test etmek icin kullanilir.          ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * MOCKMVC NEDIR?
 * ==============
 * Spring MVC test framework'unun ana sinifidir.
 * Gercek HTTP sunucusu baslatmadan controller'lari test etmenizi saglar.
 *
 * AVANTAJLARI:
 * - Hizli (gercek sunucu yok)
 * - Request/Response islemini test eder
 * - JSON serialization/deserialization test edilir
 * - Validation test edilir
 *
 * @WebMvcTest NEDIR?
 * ==================
 * Sadece web katmanini yukler (Controller, ControllerAdvice, Filters).
 * Service ve Repository katmanlari yuklenmez - mock'lanmali!
 *
 * Yuklenenler:
 * - @Controller, @RestController
 * - @ControllerAdvice (exception handling)
 * - MockMvc
 *
 * Yuklenmeyenler:
 * - @Service, @Component
 * - @Repository
 * - Full application context
 *
 * CONTROLLER TEST vs INTEGRATION TEST
 * ====================================
 *
 * Controller Test (@WebMvcTest):
 * - Sadece controller'i test eder
 * - Service mock'lanir
 * - Hizli
 *
 * Integration Test (@SpringBootTest):
 * - Tum uygulamayi yukler
 * - Gercek service ve repository kullanir
 * - Yavas ama kapsamli
 */
@WebMvcTest(AccountController.class)
@DisplayName("AccountController Unit Tests")
class AccountControllerTest {

    /**
     * MOCKMVC INJECTION
     * =================
     * Spring tarafindan otomatik olarak olusturulur ve enjekte edilir.
     * HTTP request simulasyonu yapmamizi saglar.
     */
    @Autowired
    private MockMvc mockMvc;

    /**
     * OBJECTMAPPER INJECTION
     * ======================
     * Jackson ObjectMapper, Java nesnelerini JSON'a donusturur.
     * Request body olusturmak icin kullanilir.
     */
    @Autowired
    private ObjectMapper objectMapper;

    /**
     * @MockBean
     * =========
     * Spring ApplicationContext'e mock bean ekler.
     * @Mock ile farkli: ApplicationContext'e kaydedilir.
     *
     * AccountService mock'lanir cunku:
     * - @WebMvcTest sadece web katmanini yukler
     * - Service bean'i mevcut degil
     * - Controller'in calisabilmesi icin mock gerekli
     */
    @MockBean
    private AccountService accountService;

    // Test verileri
    private AccountDTO testAccountDTO;
    private CreateAccountRequest createRequest;

    @BeforeEach
    void setUp() {
        testAccountDTO = AccountDTO.builder()
                .id(1L)
                .accountNumber("TR1234567890123456")
                .holderName("Test User")
                .balance(new BigDecimal("1000.00"))
                .accountType(AccountType.CHECKING)
                .status(AccountStatus.ACTIVE)
                .createdAt(LocalDateTime.now())
                .build();

        createRequest = CreateAccountRequest.builder()
                .holderName("New User")
                .accountType(AccountType.SAVINGS)
                .initialBalance(new BigDecimal("500.00"))
                .build();
    }

    @Nested
    @DisplayName("GET /api/accounts Tests")
    class GetAllAccountsTests {

        @Test
        @DisplayName("Should return all accounts with 200 OK")
        void shouldReturnAllAccountsWithOkStatus() throws Exception {
            // GIVEN
            AccountDTO secondAccount = AccountDTO.builder()
                    .id(2L)
                    .accountNumber("TR9876543210987654")
                    .holderName("Another User")
                    .balance(new BigDecimal("2000.00"))
                    .accountType(AccountType.SAVINGS)
                    .status(AccountStatus.ACTIVE)
                    .build();

            List<AccountDTO> accounts = Arrays.asList(testAccountDTO, secondAccount);
            when(accountService.getAllAccounts()).thenReturn(accounts);

            // WHEN & THEN
            /**
             * MOCKMVC KULLANIMI
             * =================
             *
             * mockMvc.perform(request)  - Isteği simule et
             *        .andExpect(...)    - Sonuclari dogrula
             *        .andReturn()       - Sonucu al (opsiyonel)
             *
             * perform() Metodlari:
             * - get("/path")    - GET istegi
             * - post("/path")   - POST istegi
             * - put("/path")    - PUT istegi
             * - delete("/path") - DELETE istegi
             *
             * andExpect() Dogrulamalari:
             * - status().isOk()              - HTTP 200
             * - status().isCreated()         - HTTP 201
             * - status().isNotFound()        - HTTP 404
             * - content().contentType(...)   - Content-Type header
             * - jsonPath("$.field")          - JSON alani dogrula
             */
            mockMvc.perform(get("/api/accounts")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[0].id").value(1))
                    .andExpect(jsonPath("$[0].holderName").value("Test User"))
                    .andExpect(jsonPath("$[1].id").value(2))
                    .andExpect(jsonPath("$[1].holderName").value("Another User"));

            verify(accountService, times(1)).getAllAccounts();
        }

        @Test
        @DisplayName("Should return empty list when no accounts exist")
        void shouldReturnEmptyListWhenNoAccounts() throws Exception {
            // GIVEN
            when(accountService.getAllAccounts()).thenReturn(List.of());

            // WHEN & THEN
            mockMvc.perform(get("/api/accounts")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }
    }

    @Nested
    @DisplayName("GET /api/accounts/{id} Tests")
    class GetAccountByIdTests {

        @Test
        @DisplayName("Should return account when exists")
        void shouldReturnAccountWhenExists() throws Exception {
            // GIVEN
            when(accountService.getAccountById(1L)).thenReturn(testAccountDTO);

            // WHEN & THEN
            /**
             * JSONPATH KULLANIMI
             * ==================
             *
             * JSON response icerigini sorgulamak icin kullanilir.
             * JsonPath syntax'i (jayway):
             *
             * $.field           - Root'taki alan
             * $.field.subfield  - Nested alan
             * $[0]              - Array'in ilk elemani
             * $[*].field        - Tum elemanlarin field'i
             * $.length()        - Array uzunlugu
             *
             * Ornekler:
             * jsonPath("$.id").value(1)           - id == 1
             * jsonPath("$.name").exists()         - name alani var mi?
             * jsonPath("$.items", hasSize(3))     - items array'i 3 eleman mi?
             * jsonPath("$.price").isNumber()      - price sayi mi?
             */
            mockMvc.perform(get("/api/accounts/1")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.accountNumber").value("TR1234567890123456"))
                    .andExpect(jsonPath("$.holderName").value("Test User"))
                    .andExpect(jsonPath("$.balance").value(1000.00))
                    .andExpect(jsonPath("$.accountType").value("CHECKING"))
                    .andExpect(jsonPath("$.status").value("ACTIVE"));
        }

        @Test
        @DisplayName("Should return 404 when account not found")
        void shouldReturn404WhenNotFound() throws Exception {
            // GIVEN
            when(accountService.getAccountById(99L))
                    .thenThrow(new AccountNotFoundException(99L));

            // WHEN & THEN
            mockMvc.perform(get("/api/accounts/99")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("POST /api/accounts Tests")
    class CreateAccountTests {

        @Test
        @DisplayName("Should create account and return 201")
        void shouldCreateAccountAndReturn201() throws Exception {
            // GIVEN
            AccountDTO createdAccount = AccountDTO.builder()
                    .id(1L)
                    .accountNumber("TR5555666677778888")
                    .holderName("New User")
                    .balance(new BigDecimal("500.00"))
                    .accountType(AccountType.SAVINGS)
                    .status(AccountStatus.ACTIVE)
                    .createdAt(LocalDateTime.now())
                    .build();

            when(accountService.createAccount(any(CreateAccountRequest.class)))
                    .thenReturn(createdAccount);

            // WHEN & THEN
            /**
             * POST REQUEST GONDERME
             * =====================
             *
             * .content(json)          - Request body
             * .contentType(...)       - Content-Type header
             * .accept(...)            - Accept header
             *
             * ObjectMapper.writeValueAsString():
             * Java nesnesini JSON string'e donusturur.
             */
            mockMvc.perform(post("/api/accounts")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(createRequest)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.holderName").value("New User"))
                    .andExpect(jsonPath("$.accountType").value("SAVINGS"))
                    .andExpect(jsonPath("$.balance").value(500.00));

            verify(accountService).createAccount(any(CreateAccountRequest.class));
        }

        @Test
        @DisplayName("Should return 400 for invalid request - missing holder name")
        void shouldReturn400ForMissingHolderName() throws Exception {
            // GIVEN - Invalid request (holderName is null)
            CreateAccountRequest invalidRequest = CreateAccountRequest.builder()
                    .accountType(AccountType.CHECKING)
                    .initialBalance(new BigDecimal("100.00"))
                    .build();

            // WHEN & THEN
            /**
             * VALIDATION TEST
             * ===============
             *
             * @Valid annotation'i controller'da kullanildiginda
             * validation hatalari MethodArgumentNotValidException firlatir.
             *
             * GlobalExceptionHandler bu exception'i yakalar ve
             * 400 Bad Request doner.
             */
            mockMvc.perform(post("/api/accounts")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalidRequest)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Should return 400 for negative initial balance")
        void shouldReturn400ForNegativeBalance() throws Exception {
            // GIVEN
            CreateAccountRequest invalidRequest = CreateAccountRequest.builder()
                    .holderName("Test User")
                    .accountType(AccountType.CHECKING)
                    .initialBalance(new BigDecimal("-100.00"))
                    .build();

            // WHEN & THEN
            mockMvc.perform(post("/api/accounts")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalidRequest)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("POST /api/accounts/{id}/deposit Tests")
    class DepositTests {

        @Test
        @DisplayName("Should deposit money successfully")
        void shouldDepositMoneySuccessfully() throws Exception {
            // GIVEN
            AccountDTO updatedAccount = AccountDTO.builder()
                    .id(1L)
                    .accountNumber("TR1234567890123456")
                    .holderName("Test User")
                    .balance(new BigDecimal("1500.00"))  // 1000 + 500 deposit
                    .accountType(AccountType.CHECKING)
                    .status(AccountStatus.ACTIVE)
                    .build();

            when(accountService.deposit(eq(1L), eq(new BigDecimal("500.00"))))
                    .thenReturn(updatedAccount);

            // WHEN & THEN
            mockMvc.perform(post("/api/accounts/1/deposit")
                            .param("amount", "500.00")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.balance").value(1500.00));

            verify(accountService).deposit(eq(1L), eq(new BigDecimal("500.00")));
        }

        @Test
        @DisplayName("Should return 404 when account not found for deposit")
        void shouldReturn404WhenAccountNotFoundForDeposit() throws Exception {
            // GIVEN
            when(accountService.deposit(eq(99L), any(BigDecimal.class)))
                    .thenThrow(new AccountNotFoundException(99L));

            // WHEN & THEN
            mockMvc.perform(post("/api/accounts/99/deposit")
                            .param("amount", "500.00")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("POST /api/accounts/{id}/withdraw Tests")
    class WithdrawTests {

        @Test
        @DisplayName("Should withdraw money successfully")
        void shouldWithdrawMoneySuccessfully() throws Exception {
            // GIVEN
            AccountDTO updatedAccount = AccountDTO.builder()
                    .id(1L)
                    .accountNumber("TR1234567890123456")
                    .holderName("Test User")
                    .balance(new BigDecimal("700.00"))  // 1000 - 300 withdraw
                    .accountType(AccountType.CHECKING)
                    .status(AccountStatus.ACTIVE)
                    .build();

            when(accountService.withdraw(eq(1L), eq(new BigDecimal("300.00"))))
                    .thenReturn(updatedAccount);

            // WHEN & THEN
            mockMvc.perform(post("/api/accounts/1/withdraw")
                            .param("amount", "300.00")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.balance").value(700.00));
        }

        @Test
        @DisplayName("Should return 400 for insufficient balance")
        void shouldReturn400ForInsufficientBalance() throws Exception {
            // GIVEN
            when(accountService.withdraw(eq(1L), eq(new BigDecimal("5000.00"))))
                    .thenThrow(new IllegalStateException("Yetersiz bakiye"));

            // WHEN & THEN
            mockMvc.perform(post("/api/accounts/1/withdraw")
                            .param("amount", "5000.00")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("DELETE /api/accounts/{id} Tests")
    class DeleteAccountTests {

        @Test
        @DisplayName("Should delete account and return 204")
        void shouldDeleteAccountAndReturn204() throws Exception {
            // GIVEN
            doNothing().when(accountService).deleteAccount(1L);

            // WHEN & THEN
            mockMvc.perform(delete("/api/accounts/1")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNoContent());

            verify(accountService).deleteAccount(1L);
        }

        @Test
        @DisplayName("Should return 404 when deleting non-existent account")
        void shouldReturn404WhenDeletingNonExistent() throws Exception {
            // GIVEN
            doThrow(new AccountNotFoundException(99L))
                    .when(accountService).deleteAccount(99L);

            // WHEN & THEN
            mockMvc.perform(delete("/api/accounts/99")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("PATCH /api/accounts/{id}/status Tests")
    class UpdateStatusTests {

        @Test
        @DisplayName("Should update account status successfully")
        void shouldUpdateStatusSuccessfully() throws Exception {
            // GIVEN
            AccountDTO updatedAccount = AccountDTO.builder()
                    .id(1L)
                    .accountNumber("TR1234567890123456")
                    .holderName("Test User")
                    .balance(new BigDecimal("1000.00"))
                    .accountType(AccountType.CHECKING)
                    .status(AccountStatus.FROZEN)  // Status changed
                    .build();

            when(accountService.updateStatus(eq(1L), eq(AccountStatus.FROZEN)))
                    .thenReturn(updatedAccount);

            // WHEN & THEN
            mockMvc.perform(patch("/api/accounts/1/status")
                            .param("status", "FROZEN")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("FROZEN"));
        }
    }

    @Nested
    @DisplayName("GET /api/accounts/type/{type} Tests")
    class GetAccountsByTypeTests {

        @Test
        @DisplayName("Should return accounts by type")
        void shouldReturnAccountsByType() throws Exception {
            // GIVEN
            List<AccountDTO> savingsAccounts = Arrays.asList(
                    AccountDTO.builder()
                            .id(1L)
                            .holderName("User 1")
                            .accountType(AccountType.SAVINGS)
                            .build(),
                    AccountDTO.builder()
                            .id(2L)
                            .holderName("User 2")
                            .accountType(AccountType.SAVINGS)
                            .build()
            );

            when(accountService.getAccountsByType(AccountType.SAVINGS))
                    .thenReturn(savingsAccounts);

            // WHEN & THEN
            mockMvc.perform(get("/api/accounts/type/SAVINGS")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[0].accountType").value("SAVINGS"))
                    .andExpect(jsonPath("$[1].accountType").value("SAVINGS"));
        }
    }

    @Nested
    @DisplayName("GET /api/accounts/search Tests")
    class SearchAccountsTests {

        @Test
        @DisplayName("Should search accounts by holder name")
        void shouldSearchAccountsByHolderName() throws Exception {
            // GIVEN
            List<AccountDTO> matchingAccounts = List.of(
                    AccountDTO.builder()
                            .id(1L)
                            .holderName("Ahmet Yilmaz")
                            .build()
            );

            when(accountService.searchAccounts("Ahmet"))
                    .thenReturn(matchingAccounts);

            // WHEN & THEN
            mockMvc.perform(get("/api/accounts/search")
                            .param("name", "Ahmet")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].holderName").value("Ahmet Yilmaz"));
        }
    }

    /**
     * ╔══════════════════════════════════════════════════════════════════════════════╗
     * ║                    CONTROLLER TEST BEST PRACTICES                            ║
     * ╠══════════════════════════════════════════════════════════════════════════════╣
     * ║ 1. Her endpoint icin basarili ve basarisiz senaryolar test edin             ║
     * ║ 2. Validation kurallarini test edin                                          ║
     * ║ 3. HTTP status kodlarini dogrulayin                                          ║
     * ║ 4. Response body'sini JsonPath ile dogrulayin                                ║
     * ║ 5. Service metodlarinin cagrildigini verify edin                             ║
     * ║ 6. Edge case'leri test edin (null, empty, boundary values)                   ║
     * ╚══════════════════════════════════════════════════════════════════════════════╝
     */
}
