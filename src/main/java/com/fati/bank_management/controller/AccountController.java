package com.fati.bank_management.controller;

import com.fati.bank_management.dto.AccountResponse;
import com.fati.bank_management.dto.AmountRequest;
import com.fati.bank_management.dto.CreateAccountRequest;
import com.fati.bank_management.dto.TransactionResponse;
import com.fati.bank_management.dto.UpdateAccountRequest;
import com.fati.bank_management.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
@Tag(name = "Accounts", description = "Open and view your bank accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    private Long currentUserId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    @PostMapping
    @Operation(summary = "Open a new account for the logged-in user")
    @ApiResponse(responseCode = "201", description = "Account created")
    @ApiResponse(responseCode = "400", description = "Invalid request data")
    public ResponseEntity<AccountResponse> createAccount(@AuthenticationPrincipal Jwt jwt,
                                                         @Valid @RequestBody CreateAccountRequest request) {
        AccountResponse created = accountService.createAccount(currentUserId(jwt), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @Operation(summary = "List my accounts")
    public List<AccountResponse> getMyAccounts(@AuthenticationPrincipal Jwt jwt) {
        return accountService.getMyAccounts(currentUserId(jwt));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one of my accounts")
    @ApiResponse(responseCode = "404", description = "Account not found")
    public AccountResponse getAccount(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return accountService.getAccount(id, currentUserId(jwt));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Rename one of my accounts")
    @ApiResponse(responseCode = "404", description = "Account not found")
    public AccountResponse updateAccount(@PathVariable Long id,
                                         @AuthenticationPrincipal Jwt jwt,
                                         @Valid @RequestBody UpdateAccountRequest request) {
        return accountService.updateAccount(id, currentUserId(jwt), request);
    }

    @GetMapping("/{id}/transactions")
    @Operation(summary = "List my account's transactions, newest first")
    @ApiResponse(responseCode = "404", description = "Account not found")
    public List<TransactionResponse> getTransactions(@PathVariable Long id,
                                                     @AuthenticationPrincipal Jwt jwt) {
        return accountService.getTransactions(id, currentUserId(jwt));
    }

    @PostMapping("/{id}/deposit")
    @Operation(summary = "Deposit money into my account")
    @ApiResponse(responseCode = "404", description = "Account not found")
    public TransactionResponse deposit(@PathVariable Long id,
                                       @AuthenticationPrincipal Jwt jwt,
                                       @Valid @RequestBody AmountRequest request) {
        return accountService.deposit(id, currentUserId(jwt), request);
    }

    @PostMapping("/{id}/withdraw")
    @Operation(summary = "Withdraw money from my account")
    @ApiResponse(responseCode = "400", description = "Invalid amount or insufficient funds")
    @ApiResponse(responseCode = "404", description = "Account not found")
    public TransactionResponse withdraw(@PathVariable Long id,
                                        @AuthenticationPrincipal Jwt jwt,
                                        @Valid @RequestBody AmountRequest request) {
        return accountService.withdraw(id, currentUserId(jwt), request);
    }
}