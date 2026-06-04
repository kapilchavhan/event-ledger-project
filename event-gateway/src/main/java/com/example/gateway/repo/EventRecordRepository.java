package com.example.gateway.repo;

import com.example.gateway.entity.EventRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface EventRecordRepository extends JpaRepository<EventRecord, String> {
    List<EventRecord> findByAccountIdOrderByEventTimestampAsc(String accountId);
}
