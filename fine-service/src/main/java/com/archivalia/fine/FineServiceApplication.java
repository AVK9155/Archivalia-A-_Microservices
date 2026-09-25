package com.archivalia.fine;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * FINE SERVICE - Main application.
 * Calculates and tracks late return penalties.
 * Rate: Rs. 5 per overdue day (configurable).
 */
@SpringBootApplication
@EnableDiscoveryClient
public class FineServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(FineServiceApplication.class, args);
        System.out.println("==============================================");
        System.out.println(" ARCHIVALIA - Fine Service STARTED on port 8083");
        System.out.println(" H2 Console: http://localhost:8083/h2-console");
        System.out.println(" Fine API: http://localhost:8083/api/fine");
        System.out.println("==============================================");
    }
}
