package com.fati.bank_management.service;

import com.fati.bank_management.dto.AccountResponse;
import com.fati.bank_management.dto.AmountRequest;
import com.fati.bank_management.dto.CreateAccountRequest;
import com.fati.bank_management.dto.TransactionResponse;
import com.fati.bank_management.dto.UpdateAccountRequest;
import com.fati.bank_management.entity.Account;
import com.fati.bank_management.entity.Transaction;
import com.fati.bank_management.entity.TransactionType;
import com.fati.bank_management.entity.User;
import com.fati.bank_management.exception.AccountNotFoundException;
import com.fati.bank_management.exception.InsufficientFundsException;
import com.fati.bank_management.exception.UserNotFoundException;
import com.fati.bank_management.repository.AccountRepository;
import com.fati.bank_management.repository.TransactionRepository;
import com.fati.bank_management.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.List;
import java.util.UUID;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final SecureRandom random = new SecureRandom();

    public AccountService(AccountRepository accountRepository,
                          UserRepository userRepository,
                          TransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public AccountResponse createAccount(CreateAccountRequest request) {
        User owner = userRepository.findById(request.userId())
                .orElseThrow(() -> new UserNotFoundException(request.userId()));

        Account account = new Account();
        account.setUser(owner);
        account.setAccountName(request.accountName().trim());
        account.setAccountType(request.accountType());
        account.setAccountNumber(generateAccountNumber());

        Account saved = accountRepository.save(account);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccount(Long id) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException(id));
        return toResponse(account);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAccountsByUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
        return accountRepository.findByUserId(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public AccountResponse updateAccount(Long id, UpdateAccountRequest request) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException(id));

        account.setAccountName(request.accountName().trim());

        return toResponse(account);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactions(Long accountId) {
        if (!accountRepository.existsById(accountId)) {
            throw new AccountNotFoundException(accountId);
        }
        return transactionRepository.findByAccountIdOrderByCreatedAtDesc(accountId).stream()
                .map(this::toTransactionResponse)
                .toList();
    }

    @Transactional
    public TransactionResponse deposit(Long accountId, AmountRequest request) {
        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));

        BigDecimal amount = request.amount();
        account.setBalance(account.getBalance().add(amount));

        Transaction saved = recordTransaction(account, TransactionType.DEPOSIT, amount);
        return toTransactionResponse(saved);
    }

    @Transactional
    public TransactionResponse withdraw(Long accountId, AmountRequest request) {
        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));

        BigDecimal amount = request.amount();

        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException();
        }

        account.setBalance(account.getBalance().subtract(amount));

        Transaction saved = recordTransaction(account, TransactionType.WITHDRAWAL, amount);
        return toTransactionResponse(saved);
    }

    private Transaction recordTransaction(Account account, TransactionType type, BigDecimal amount) {
        Transaction transaction = new Transaction();
        transaction.setReference("TXN-" + UUID.randomUUID().toString()
                .replace("-", "").substring(0, 12).toUpperCase());
        transaction.setType(type);
        transaction.setAmount(amount);
        transaction.setBalanceAfter(account.getBalance());
        transaction.setAccount(account);
        return transactionRepository.save(transaction);
    }

    private String generateAccountNumber() {
        String number;
        do {
            number = String.format("%010d", random.nextLong(10_000_000_000L));
        } while (accountRepository.existsByAccountNumber(number));
        return number;
    }

    private AccountResponse toResponse(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getAccountNumber(),
                account.getAccountName(),
                account.getAccountType(),
                account.getBalance(),
                account.getUser().getId(),
                account.getCreatedAt()
        );
    }

    private TransactionResponse toTransactionResponse(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getReference(),
                transaction.getType(),
                transaction.getAmount(),
                transaction.getBalanceAfter(),
                transaction.getAccount().getId(),
                transaction.getCreatedAt()
        );
    }
}