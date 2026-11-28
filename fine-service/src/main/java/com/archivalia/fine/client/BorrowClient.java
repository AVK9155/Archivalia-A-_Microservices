package com.archivalia.fine.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.Map;

/**
 * Feign client to query overdue borrow records from BORROW-SERVICE.
 */
@FeignClient(name = "BORROW-SERVICE")
public interface BorrowClient {

    @GetMapping("/api/borrow/overdue")
    List<Map<String, Object>> getOverdueRecords();
}
