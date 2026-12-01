package com.bank.dto;

import com.bank.model.Currency;
import com.bank.model.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class BankingDtos {

    private BankingDtos() {}

    public record CreateAccountRequest(
            @NotBlank(message = "Owner name is required") String ownerName,
            @NotBlank(message = "PIN is required")
            @Pattern(regexp = "^\\d{4}$", message = "PIN must contain exactly 4 digits") String pinCode,
            @NotNull(message = "Initial balance is required")
            @DecimalMin(value = "0.00", message = "Initial balance cannot be negative") BigDecimal initialBalance,
            @NotNull(message = "Currency is required") Currency currency
    ) {}

    public record DepositRequest(
            @NotNull(message = "Amount is required")
            @DecimalMin(value = "0.01", message = "Amount must be greater than zero") BigDecimal amount
    ) {}

    public record WithdrawRequest(
            @NotBlank(message = "PIN is required")
            @Pattern(regexp = "^\\d{4}$", message = "PIN must contain exactly 4 digits") String pinCode,
            @NotNull(message = "Amount is required")
            @DecimalMin(value = "0.01", message = "Amount must be greater than zero") BigDecimal amount
    ) {}

    public record TransferRequest(
            @NotBlank(message = "Sender account number is required") String senderNumber,
            @NotBlank(message = "Receiver account number is required") String receiverNumber,
            @NotBlank(message = "PIN is required")
            @Pattern(regexp = "^\\d{4}$", message = "PIN must contain exactly 4 digits") String pinCode,
            @NotNull(message = "Amount is required")
            @DecimalMin(value = "0.01", message = "Amount must be greater than zero") BigDecimal amount
    ) {}

    public record AccountCreatedResponse(
            String accountNumber,
            String ownerName,
            BigDecimal balance,
            Currency currency,
            String message
    ) {}

    public record OperationResponse(String message) {}

    public record TransactionResponse(
            Long transactionId,
            String senderAccountNumber,
            String receiverAccountNumber,
            BigDecimal amount,
            LocalDateTime timestamp,
            TransactionType type
    ) {}

    public record AccountStatementResponse(String accountNumber, List<TransactionResponse> transactions) {}

    public record AnalyticsResponse(Currency currency, BigDecimal totalBalance, long transferCount) {}

    public record ApiErrorResponse(String message) {}
}
