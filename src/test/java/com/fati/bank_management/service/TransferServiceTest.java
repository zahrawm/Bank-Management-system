package com.fati.bank_management.service;

import com.fati.bank_management.dto.TransferRequest;
import com.fati.bank_management.dto.TransferResponse;
import com.fati.bank_management.entity.Account;
import com.fati.bank_management.entity.Transaction;
import com.fati.bank_management.entity.TransactionType;
import com.fati.bank_management.exception.AccountNotFoundException;
import com.fati.bank_management.exception.InsufficientFundsException;
import com.fati.bank_management.exception.InvalidTransferException;
import com.fati.bank_management.repository.AccountRepository;
import com.fati.bank_management.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    private static final Long CALLER_ID = 10L;
    private static final Long OTHER_USER_ID = 20L;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private TransferService transferService;

    private Account account(Long id, String balance) {
        Account account = new Account();
        account.setId(id);
        account.setBalance(new BigDecimal(balance));
        return account;
    }

    @Test
    void transfer_movesMoney_andRecordsTwoTransactionsWithSameReference() {
        Account from = account(1L, "500.00");
        Account to = account(2L, "50.00");

        when(accountRepository.findByIdAndUserIdForUpdate(1L, CALLER_ID)).thenReturn(Optional.of(from));
        when(accountRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(to));
        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TransferResponse response = transferService.transfer(
                CALLER_ID, new TransferRequest(1L, 2L, new BigDecimal("100.00")));

        assertEquals(new BigDecimal("400.00"), from.getBalance());
        assertEquals(new BigDecimal("150.00"), to.getBalance());
        assertEquals(new BigDecimal("400.00"), response.fromBalanceAfter());
        assertTrue(response.reference().startsWith("TXN-"));

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository, times(2)).save(captor.capture());
        List<Transaction> saved = captor.getAllValues();

        Transaction out = saved.get(0);
        Transaction in = saved.get(1);
        assertEquals(TransactionType.TRANSFER_OUT, out.getType());
        assertEquals(TransactionType.TRANSFER_IN, in.getType());
        assertEquals(out.getReference(), in.getReference());
        assertEquals(new BigDecimal("400.00"), out.getBalanceAfter());
        assertEquals(new BigDecimal("150.00"), in.getBalanceAfter());
    }

    @Test
    void transfer_movesMoneyTheRightWay_whenSenderHasTheHigherId() {
        Account receiver = account(1L, "50.00");
        Account sender = account(2L, "500.00");

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(receiver));
        when(accountRepository.findByIdAndUserIdForUpdate(2L, CALLER_ID)).thenReturn(Optional.of(sender));
        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        transferService.transfer(CALLER_ID, new TransferRequest(2L, 1L, new BigDecimal("100.00")));

        assertEquals(new BigDecimal("400.00"), sender.getBalance());
        assertEquals(new BigDecimal("150.00"), receiver.getBalance());
    }

    @Test
    void transfer_throwsInvalidTransfer_whenSameAccount() {
        assertThrows(InvalidTransferException.class,
                () -> transferService.transfer(CALLER_ID, new TransferRequest(1L, 1L, new BigDecimal("10.00"))));

        verifyNoInteractions(accountRepository, transactionRepository);
    }

    @Test
    void transfer_throwsInsufficientFunds_andChangesNothing() {
        Account from = account(1L, "100.00");
        Account to = account(2L, "50.00");

        when(accountRepository.findByIdAndUserIdForUpdate(1L, CALLER_ID)).thenReturn(Optional.of(from));
        when(accountRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(to));

        assertThrows(InsufficientFundsException.class,
                () -> transferService.transfer(CALLER_ID, new TransferRequest(1L, 2L, new BigDecimal("500.00"))));

        assertEquals(new BigDecimal("100.00"), from.getBalance());
        assertEquals(new BigDecimal("50.00"), to.getBalance());
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void transfer_throwsAccountNotFound_whenDestinationDoesNotExist() {
        Account from = account(1L, "500.00");

        when(accountRepository.findByIdAndUserIdForUpdate(1L, CALLER_ID)).thenReturn(Optional.of(from));
        when(accountRepository.findByIdForUpdate(9999L)).thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class,
                () -> transferService.transfer(CALLER_ID, new TransferRequest(1L, 9999L, new BigDecimal("10.00"))));

        assertEquals(new BigDecimal("500.00"), from.getBalance());
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void transfer_throwsAccountNotFound_whenSenderAccountBelongsToSomeoneElse() {
        // The caller (user 20) tries to send money out of account 1, which is not theirs
        when(accountRepository.findByIdAndUserIdForUpdate(1L, OTHER_USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class,
                () -> transferService.transfer(OTHER_USER_ID, new TransferRequest(1L, 2L, new BigDecimal("10.00"))));

        // The sender must never be looked up without the owner check
        verify(accountRepository, never()).findByIdForUpdate(anyLong());
        verify(transactionRepository, never()).save(any(Transaction.class));
    }
}