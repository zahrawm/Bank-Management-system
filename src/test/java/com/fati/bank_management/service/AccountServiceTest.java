package com.fati.bank_management.service;

import com.fati.bank_management.dto.AccountResponse;
import com.fati.bank_management.dto.AmountRequest;
import com.fati.bank_management.dto.CreateAccountRequest;
import com.fati.bank_management.dto.TransactionResponse;
import com.fati.bank_management.entity.Account;
import com.fati.bank_management.entity.AccountType;
import com.fati.bank_management.entity.Transaction;
import com.fati.bank_management.entity.TransactionType;
import com.fati.bank_management.entity.User;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    private static final Long OWNER_ID = 10L;
    private static final Long OTHER_USER_ID = 20L;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private AccountService accountService;

    private Account account(Long id, String balance) {
        Account account = new Account();
        account.setId(id);
        account.setBalance(new BigDecimal(balance));
        return account;
    }

    @Test
    void createAccount_setsTheLoggedInUserAsOwner() {
        User owner = new User();
        owner.setId(OWNER_ID);

        when(userRepository.findById(OWNER_ID)).thenReturn(Optional.of(owner));
        when(accountRepository.existsByAccountNumber(anyString())).thenReturn(false);
        when(accountRepository.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AccountResponse response = accountService.createAccount(
                OWNER_ID, new CreateAccountRequest("Fati Savings", AccountType.SAVINGS));

        assertEquals(OWNER_ID, response.userId());
        assertEquals(10, response.accountNumber().length());
        assertEquals(AccountType.SAVINGS, response.accountType());
        assertEquals(BigDecimal.ZERO, response.balance());
    }

    @Test
    void deposit_increasesBalance() {
        Account account = account(1L, "100.00");

        when(accountRepository.findByIdAndUserIdForUpdate(1L, OWNER_ID))
                .thenReturn(Optional.of(account));
        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TransactionResponse response = accountService.deposit(
                1L, OWNER_ID, new AmountRequest(new BigDecimal("50.00")));

        assertEquals(new BigDecimal("150.00"), account.getBalance());
        assertEquals(TransactionType.DEPOSIT, response.type());
    }

    @Test
    void withdraw_reducesBalance_whenFundsAreEnough() {
        Account account = account(1L, "500.00");

        when(accountRepository.findByIdAndUserIdForUpdate(1L, OWNER_ID))
                .thenReturn(Optional.of(account));
        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TransactionResponse response = accountService.withdraw(
                1L, OWNER_ID, new AmountRequest(new BigDecimal("120.50")));

        assertEquals(new BigDecimal("379.50"), account.getBalance());
        assertEquals(TransactionType.WITHDRAWAL, response.type());
        assertEquals(new BigDecimal("379.50"), response.balanceAfter());
    }

    @Test
    void withdraw_throwsInsufficientFunds_whenAmountIsMoreThanBalance() {
        Account account = account(1L, "100.00");

        when(accountRepository.findByIdAndUserIdForUpdate(1L, OWNER_ID))
                .thenReturn(Optional.of(account));

        assertThrows(InsufficientFundsException.class,
                () -> accountService.withdraw(1L, OWNER_ID, new AmountRequest(new BigDecimal("500.00"))));

        assertEquals(new BigDecimal("100.00"), account.getBalance());
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void withdraw_throwsAccountNotFound_whenAccountDoesNotExist() {
        when(accountRepository.findByIdAndUserIdForUpdate(99L, OWNER_ID))
                .thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class,
                () -> accountService.withdraw(99L, OWNER_ID, new AmountRequest(new BigDecimal("10.00"))));

        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void withdraw_throwsAccountNotFound_whenAccountBelongsToSomeoneElse() {
        // Account 1 exists, but the lookup scoped to user 20 finds nothing
        when(accountRepository.findByIdAndUserIdForUpdate(1L, OTHER_USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class,
                () -> accountService.withdraw(1L, OTHER_USER_ID, new AmountRequest(new BigDecimal("10.00"))));

        // The service must never use the unscoped lookup for a withdrawal
        verify(accountRepository, never()).findByIdForUpdate(anyLong());
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void getAccount_throwsAccountNotFound_whenAccountBelongsToSomeoneElse() {
        when(accountRepository.findByIdAndUserId(1L, OTHER_USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class,
                () -> accountService.getAccount(1L, OTHER_USER_ID));
    }
}