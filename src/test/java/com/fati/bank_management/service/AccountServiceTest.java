package com.fati.bank_management.service;

import com.fati.bank_management.dto.AmountRequest;
import com.fati.bank_management.dto.TransactionResponse;
import com.fati.bank_management.entity.Account;
import com.fati.bank_management.entity.Transaction;
import com.fati.bank_management.entity.TransactionType;
import com.fati.bank_management.exception.AccountNotFoundException;
import com.fati.bank_management.exception.InsufficientFundsException;
import com.fati.bank_management.repository.AccountRepository;
import com.fati.bank_management.repository.TransactionRepository;
import com.fati.bank_management.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private AccountService accountService;

    @Test
    void withdraw_reducesBalance_whenFundsAreEnough() {
        // Arrange
        Account account = new Account();
        account.setId(1L);
        account.setBalance(new BigDecimal("500.00"));

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(account));
        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        TransactionResponse response =
                accountService.withdraw(1L, new AmountRequest(new BigDecimal("120.50")));

        // Assert
        assertEquals(new BigDecimal("379.50"), account.getBalance());
        assertEquals(TransactionType.WITHDRAWAL, response.type());
        assertEquals(new BigDecimal("379.50"), response.balanceAfter());
    }

    @Test
    void withdraw_throwsInsufficientFunds_whenAmountIsMoreThanBalance() {
        // Arrange
        Account account = new Account();
        account.setId(1L);
        account.setBalance(new BigDecimal("100.00"));

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(account));

        // Act + Assert
        assertThrows(InsufficientFundsException.class,
                () -> accountService.withdraw(1L, new AmountRequest(new BigDecimal("500.00"))));

        // Nothing should have changed
        assertEquals(new BigDecimal("100.00"), account.getBalance());
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void withdraw_throwsAccountNotFound_whenAccountDoesNotExist() {
        // Arrange
        when(accountRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThrows(AccountNotFoundException.class,
                () -> accountService.withdraw(99L, new AmountRequest(new BigDecimal("10.00"))));

        verify(transactionRepository, never()).save(any(Transaction.class));
    }
}