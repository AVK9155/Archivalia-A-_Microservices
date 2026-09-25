package com.archivalia.borrow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * BORROW SERVICE - Main application.
 *
 * @EnableFeignClients - Activates Feign for inter-service HTTP calls
 * @EnableDiscoveryClient - Registers with Eureka
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients  // MUST have this for Feign clients to work!
public class BorrowServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(BorrowServiceApplication.class, args);
        System.out.println("==============================================");
        System.out.println(" ARCHIVALIA - Borrow Service STARTED on port 8082");
        System.out.println(" H2 Console: http://localhost:8082/h2-console");
        System.out.println(" Borrow API: http://localhost:8082/api/borrow");
        System.out.println("==============================================");
    }
}
