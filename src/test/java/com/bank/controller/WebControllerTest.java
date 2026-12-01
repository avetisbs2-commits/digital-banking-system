package com.bank.controller;

import com.bank.config.PinSecurityConfiguration;
import com.bank.exception.InsufficientFundsException;
import com.bank.exception.PinVerificationException;
import com.bank.model.AccountEntity;
import com.bank.model.Currency;
import com.bank.model.TransactionEntity;
import com.bank.model.TransactionType;
import com.bank.service.BankService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

class WebControllerTest {

    @Test
    void dashboardStillUsesTheThymeleafView() throws Exception {
        MockMvc mockMvc = mockMvc(new StubBankService());
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"));
    }

    @Test
    void createsAccountAsJsonWithoutReturningPinOrHash() throws Exception {
        StubBankService bankService = new StubBankService();
        mockMvc(bankService).perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerName":"Test User","pinCode":"4826","initialBalance":0,"currency":"AMD"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountNumber").value("AM1234567890"))
                .andExpect(jsonPath("$.message").value("Account created successfully"))
                .andExpect(result -> {
                    String body = result.getResponse().getContentAsString();
                    assertFalse(body.contains("4826"));
                    assertFalse(body.contains(bankService.pinHash));
                });
        assertEquals("4826", bankService.createdPin);
    }

    @Test
    void rejectsInvalidAccountPinWithBadRequest() throws Exception {
        mockMvc(new StubBankService()).perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerName":"Test User","pinCode":"bad","initialBalance":0,"currency":"AMD"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("PIN must contain exactly 4 digits"));
    }

    @Test
    void depositEndpointReturnsJsonAndCallsBankService() throws Exception {
        StubBankService bankService = new StubBankService();
        mockMvc(bankService).perform(post("/api/accounts/AM1234567890/deposits")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":\"10.00\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Deposit completed successfully"));
        assertEquals("AM1234567890", bankService.depositedAccountNumber);
        assertEquals(new BigDecimal("10.00"), bankService.depositedAmount);
    }

    @Test
    void withdrawEndpointReturnsJsonAndMapsIncorrectPinToUnauthorized() throws Exception {
        StubBankService bankService = new StubBankService();
        MockMvc mockMvc = mockMvc(bankService);
        mockMvc.perform(post("/api/accounts/AM1234567890/withdrawals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pinCode\":\"4826\",\"amount\":\"5.00\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Withdrawal completed successfully"));
        assertEquals("4826", bankService.verifiedPin);

        bankService.rejectPin = true;
        mockMvc.perform(post("/api/accounts/AM1234567890/withdrawals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pinCode\":\"1111\",\"amount\":\"5.00\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Incorrect PIN."));
    }

    @Test
    void transferEndpointReturnsJsonAndMapsInsufficientFunds() throws Exception {
        StubBankService bankService = new StubBankService();
        MockMvc mockMvc = mockMvc(bankService);
        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"senderNumber":"AM1234567890","receiverNumber":"AM1234567891","pinCode":"4826","amount":10}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Transfer completed successfully"));
        assertEquals("AM1234567890", bankService.transferSender);

        bankService.insufficientFunds = true;
        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"senderNumber":"AM1234567890","receiverNumber":"AM1234567891","pinCode":"4826","amount":10}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Insufficient funds"));
    }

    @Test
    void statementReturnsTransactionDtosAndAnalyticsReturnsTotals() throws Exception {
        MockMvc mockMvc = mockMvc(new StubBankService());
        mockMvc.perform(get("/api/accounts/AM1234567890/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value("AM1234567890"))
                .andExpect(jsonPath("$.transactions[0].type").value("DEPOSIT"))
                .andExpect(jsonPath("$.transactions[0].amount").value(25.0));

        mockMvc.perform(get("/api/analytics").param("currency", "AMD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currency").value("AMD"))
                .andExpect(jsonPath("$.totalBalance").value(100.0))
                .andExpect(jsonPath("$.transferCount").value(3));
    }

    private MockMvc mockMvc(StubBankService service) {
        return MockMvcBuilders.standaloneSetup(new WebController(service)).build();
    }

    private static class StubBankService extends BankService {
        private String pinHash;
        private String createdPin;
        private String verifiedPin;
        private String depositedAccountNumber;
        private BigDecimal depositedAmount;
        private String transferSender;
        private boolean rejectPin;
        private boolean insufficientFunds;

        StubBankService() {
            super(null, null, new PinSecurityConfiguration().pinPasswordEncoder(), Clock.systemUTC());
            pinHash = new PinSecurityConfiguration().pinPasswordEncoder().encode("4826");
        }

        @Override
        public AccountEntity createAccount(String ownerName, String pinCode, BigDecimal initialBalance, Currency currency) {
            createdPin = pinCode;
            return new AccountEntity("AM1234567890", ownerName, pinHash, initialBalance, currency);
        }

        @Override
        public void deposit(String accountNumber, BigDecimal amount) {
            depositedAccountNumber = accountNumber;
            depositedAmount = amount;
        }

        @Override
        public void withdraw(String accountNumber, String pinCode, BigDecimal amount) throws PinVerificationException {
            verifiedPin = pinCode;
            if (rejectPin) throw new PinVerificationException("Incorrect PIN.");
        }

        @Override
        public void transfer(String senderNumber, String receiverNumber, String pinCode, BigDecimal amount)
                throws PinVerificationException {
            transferSender = senderNumber;
            if (insufficientFunds) throw new InsufficientFundsException("Insufficient funds");
        }

        @Override
        public List<TransactionEntity> getAccountStatement(String accountNumber) {
            return List.of(new TransactionEntity(null, accountNumber, new BigDecimal("25.00"), TransactionType.DEPOSIT));
        }

        @Override
        public BigDecimal getTotalBalanceByCurrency(Currency currency) {
            return new BigDecimal("100.00");
        }

        @Override
        public long getTransactionCountByType(TransactionType type) {
            return 3;
        }
    }
}
