package com.fati.bank_management.controller;

import com.fati.bank_management.dto.TransferRequest;
import com.fati.bank_management.dto.TransferResponse;
import com.fati.bank_management.service.TransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transfers")
@Tag(name = "Transfers", description = "Move money between accounts")
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping
    @Operation(summary = "Transfer money from one of my accounts to another account")
    @ApiResponse(responseCode = "200", description = "Transfer successful")
    @ApiResponse(responseCode = "400", description = "Invalid amount, same account, or insufficient funds")
    @ApiResponse(responseCode = "404", description = "Account not found")
    public TransferResponse transfer(@AuthenticationPrincipal Jwt jwt,
                                     @Valid @RequestBody TransferRequest request) {
        return transferService.transfer(Long.valueOf(jwt.getSubject()), request);
    }
}