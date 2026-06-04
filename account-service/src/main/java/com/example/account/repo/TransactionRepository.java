package com.example.account.repo;

import com.example.account.entity.AccountTransaction;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.*;

public interface TransactionRepository extends JpaRepository<AccountTransaction, String> {
    @Query("select coalesce(sum(case when t.type='CREDIT' then t.amount else -t.amount end),0) from AccountTransaction t where t.accountId=:accountId")
    BigDecimal balance(@Param("accountId") String accountId);

    List<AccountTransaction> findTop10ByAccountIdOrderByEventTimestampDesc(String accountId);
}
