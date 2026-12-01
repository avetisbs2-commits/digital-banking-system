package com.bank.controller;

import com.bank.dto.BankingDtos.AccountCreatedResponse;
import com.bank.dto.BankingDtos.AccountStatementResponse;
import com.bank.dto.BankingDtos.AnalyticsResponse;
import com.bank.dto.BankingDtos.ApiErrorResponse;
import com.bank.dto.BankingDtos.CreateAccountRequest;
import com.bank.dto.BankingDtos.DepositRequest;
import com.bank.dto.BankingDtos.OperationResponse;
import com.bank.dto.BankingDtos.TransactionResponse;
import com.bank.dto.BankingDtos.TransferRequest;
import com.bank.dto.BankingDtos.WithdrawRequest;
import com.bank.exception.AccountNotFoundException;
import com.bank.exception.BankingException;
import com.bank.exception.InsufficientFundsException;
import com.bank.exception.PinVerificationException;
import com.bank.model.Currency;
import com.bank.model.TransactionType;
import com.bank.service.BankService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.ModelAndView;

import java.math.BigDecimal;
import java.util.List;

@RestController
@Tag(name = "Banking", description = "Account and transaction operations")
public class WebController {

    private final BankService bankService;

    public WebController(BankService bankService) {
        this.bankService = bankService;
    }

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    @Operation(hidden = true)
    public ModelAndView index() {
        return new ModelAndView("index");
    }

    @PostMapping("/api/accounts")
    public ResponseEntity<AccountCreatedResponse> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        var account = bankService.createAccount(
                request.ownerName(), request.pinCode(), request.initialBalance(), request.currency()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(new AccountCreatedResponse(
                account.getAccountNumber(), account.getOwnerName(), account.getBalance(), account.getCurrency(),
                "Account created successfully"
        ));
    }

    @PostMapping("/api/accounts/{accountNumber}/deposits")
    public OperationResponse deposit(
            @PathVariable String accountNumber,
            @Valid @RequestBody DepositRequest request
    ) {
        bankService.deposit(accountNumber, request.amount());
        return new OperationResponse("Deposit completed successfully");
    }

    @PostMapping("/api/accounts/{accountNumber}/withdrawals")
    public OperationResponse withdraw(
            @PathVariable String accountNumber,
            @Valid @RequestBody WithdrawRequest request
    ) throws PinVerificationException {
        bankService.withdraw(accountNumber, request.pinCode(), request.amount());
        return new OperationResponse("Withdrawal completed successfully");
    }

    @PostMapping("/api/transfers")
    public OperationResponse transfer(@Valid @RequestBody TransferRequest request) throws PinVerificationException {
        bankService.transfer(
                request.senderNumber(), request.receiverNumber(), request.pinCode(), request.amount()
        );
        return new OperationResponse("Transfer completed successfully");
    }

    @GetMapping("/api/accounts/{accountNumber}/transactions")
    public AccountStatementResponse statement(@PathVariable String accountNumber) {
        List<TransactionResponse> transactions = bankService.getAccountStatement(accountNumber).stream()
                .map(transaction -> new TransactionResponse(
                        transaction.getTransactionId(),
                        transaction.getSenderAccountNumber(),
                        transaction.getReceiverAccountNumber(),
                        transaction.getAmount(),
                        transaction.getTimestamp(),
                        transaction.getType()
                ))
                .toList();
        return new AccountStatementResponse(accountNumber, transactions);
    }

    @GetMapping("/api/analytics")
    public AnalyticsResponse analytics(@RequestParam Currency currency) {
        BigDecimal total = bankService.getTotalBalanceByCurrency(currency);
        long transferCount = bankService.getTransactionCountByType(TransactionType.TRANSFER);
        return new AnalyticsResponse(currency, total, transferCount);
    }

    @ExceptionHandler(AccountNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> accountNotFound(AccountNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(PinVerificationException.class)
    public ResponseEntity<ApiErrorResponse> pinVerificationFailed(PinVerificationException exception) {
        return error(HttpStatus.UNAUTHORIZED, exception.getMessage());
    }

    @ExceptionHandler(InsufficientFundsException.class)
    public ResponseEntity<ApiErrorResponse> insufficientFunds(InsufficientFundsException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(BankingException.class)
    public ResponseEntity<ApiErrorResponse> bankingRequestFailed(BankingException exception) {
        return error(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> invalidRequest(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .distinct()
                .findFirst()
                .orElse("Request validation failed");
        return error(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseEntity<ApiErrorResponse> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ApiErrorResponse(message));
    }
}
