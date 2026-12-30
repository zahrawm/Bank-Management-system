package com.fati.bank_management;

import com.fati.bank_management.dto.AmountRequest;
import com.fati.bank_management.entity.Account;
import com.fati.bank_management.entity.AccountType;
import com.fati.bank_management.exception.InsufficientFundsException;
import com.fati.bank_management.repository.AccountRepository;
import com.fati.bank_management.service.AccountService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

@SpringBootTest(properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "eureka.client.enabled=false"})
@ActiveProfiles("local")
@Import(WithdrawalLockTest.Database.class)
class WithdrawalLockTest {

    @TestConfiguration
    static class Database {
        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:16");
        }
    }

    @Autowired AccountService accountService;
    @Autowired AccountRepository accountRepository;

    @Test
    void twoWithdrawalsAtOnce_onlyOneSucceeds() throws Exception {
        Account account = new Account();
        account.setUserId(999L);
        account.setAccountName("Lock test");
        account.setAccountType(AccountType.values()[0]);
        account.setAccountNumber("0000000001");
        account.setBalance(new BigDecimal("100.00"));
        Long id = accountRepository.save(account).getId();

        Callable<Object> withdraw = () ->
                accountService.withdraw(id, 999L, new AmountRequest(new BigDecimal("80.00")));

        int rejected = 0;
        try (var pool = Executors.newFixedThreadPool(2)) {
            for (var result : pool.invokeAll(List.of(withdraw, withdraw))) {
                try {
                    result.get();
                } catch (ExecutionException e) {
                    assertInstanceOf(InsufficientFundsException.class, e.getCause());
                    rejected++;
                }
            }
        }

        assertEquals(1, rejected);
        BigDecimal balance = accountRepository.findById(id).orElseThrow().getBalance();
        assertEquals(0, balance.compareTo(new BigDecimal("20.00")));
    }
}
