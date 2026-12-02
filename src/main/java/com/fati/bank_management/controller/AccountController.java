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
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
@Tag(name = "Accounts", description = "Open and view bank accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    @Operation(summary = "Open a new account for a user")
    @ApiResponse(responseCode = "201", description = "Account created")
    @ApiResponse(responseCode = "400", description = "Invalid request data")
    @ApiResponse(responseCode = "404", description = "User not found")
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        AccountResponse created = accountService.createAccount(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one account by id")
    @ApiResponse(responseCode = "200", description = "Account found")
    @ApiResponse(responseCode = "404", description = "Account not found")
    public AccountResponse getAccount(@PathVariable Long id) {
        return accountService.getAccount(id);
    }

    @GetMapping
    @Operation(summary = "List all accounts of one user")
    @ApiResponse(responseCode = "200", description = "Accounts returned")
    @ApiResponse(responseCode = "404", description = "User not found")
    public List<AccountResponse> getAccountsByUser(@RequestParam Long userId) {
        return accountService.getAccountsByUser(userId);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Rename an account")
    @ApiResponse(responseCode = "200", description = "Account renamed")
    @ApiResponse(responseCode = "400", description = "Invalid request data")
    @ApiResponse(responseCode = "404", description = "Account not found")
    public AccountResponse updateAccount(@PathVariable Long id,
                                         @Valid @RequestBody UpdateAccountRequest request) {
        return accountService.updateAccount(id, request);
    }

    @GetMapping("/{id}/transactions")
    @Operation(summary = "List an account's transactions, newest first")
    @ApiResponse(responseCode = "200", description = "Transactions returned")
    @ApiResponse(responseCode = "404", description = "Account not found")
    public List<TransactionResponse> getTransactions(@PathVariable Long id) {
        return accountService.getTransactions(id);
    }

    @PostMapping("/{id}/deposit")
    @Operation(summary = "Deposit money into an account")
    @ApiResponse(responseCode = "200", description = "Deposit successful")
    @ApiResponse(responseCode = "400", description = "Invalid amount")
    @ApiResponse(responseCode = "404", description = "Account not found")
    public TransactionResponse deposit(@PathVariable Long id,
                                       @Valid @RequestBody AmountRequest request) {
        return accountService.deposit(id, request);
    }

    @PostMapping("/{id}/withdraw")
    @Operation(summary = "Withdraw money from an account")
    @ApiResponse(responseCode = "200", description = "Withdrawal successful")
    @ApiResponse(responseCode = "400", description = "Invalid amount or insufficient funds")
    @ApiResponse(responseCode = "404", description = "Account not found")
    public TransactionResponse withdraw(@PathVariable Long id,
                                        @Valid @RequestBody AmountRequest request) {
        return accountService.withdraw(id, request);
    }
}