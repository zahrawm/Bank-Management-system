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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Service
public class TransferService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    public TransferService(AccountRepository accountRepository,
                           TransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public TransferResponse transfer(Long currentUserId, TransferRequest request) {
        Long fromId = request.fromAccountId();
        Long toId = request.toAccountId();
        BigDecimal amount = request.amount();

        if (fromId.equals(toId)) {
            throw new InvalidTransferException("Cannot transfer to the same account");
        }

        // Always lock the lower id first, so two opposite transfers can never deadlock
        Long firstId = Math.min(fromId, toId);
        Long secondId = Math.max(fromId, toId);

        Account first = lockAccount(firstId, fromId, currentUserId);
        Account second = lockAccount(secondId, fromId, currentUserId);

        Account from = fromId.equals(firstId) ? first : second;
        Account to = fromId.equals(firstId) ? second : first;

        if (from.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException();
        }

        from.setBalance(from.getBalance().subtract(amount));
        to.setBalance(to.getBalance().add(amount));

        String reference = generateReference();
        Transaction out = recordTransaction(reference, from, TransactionType.TRANSFER_OUT, amount);
        recordTransaction(reference, to, TransactionType.TRANSFER_IN, amount);

        return new TransferResponse(
                reference,
                from.getId(),
                to.getId(),
                amount,
                from.getBalance(),
                out.getCreatedAt()
        );
    }

    // The sender's account must belong to the caller. The receiver's account can be anyone's.
    private Account lockAccount(Long id, Long senderId, Long currentUserId) {
        Optional<Account> account = id.equals(senderId)
                ? accountRepository.findByIdAndUserIdForUpdate(id, currentUserId)
                : accountRepository.findByIdForUpdate(id);
        return account.orElseThrow(() -> new AccountNotFoundException(id));
    }

    private Transaction recordTransaction(String reference, Account account,
                                          TransactionType type, BigDecimal amount) {
        Transaction transaction = new Transaction();
        transaction.setReference(reference);
        transaction.setType(type);
        transaction.setAmount(amount);
        transaction.setBalanceAfter(account.getBalance());
        transaction.setAccount(account);
        return transactionRepository.save(transaction);
    }

    private String generateReference() {
        return "TXN-" + UUID.randomUUID().toString()
                .replace("-", "").substring(0, 12).toUpperCase();
    }
}