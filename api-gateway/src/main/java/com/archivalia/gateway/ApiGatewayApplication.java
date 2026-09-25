package com.archivalia.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API GATEWAY - The "Security Guard + Traffic Director" of our system.
 *
 * WHY DO WE NEED AN API GATEWAY?
 * Without a gateway, clients would need to know:
 *   - Book Service is at port 8081
 *   - Borrow Service is at port 8082
 *   - Fine Service is at port 8083
 *
 * With a gateway, the client only knows ONE address: localhost:8080
 * The gateway handles:
 * 1. ROUTING: /api/books/** -> Book Service, /api/borrow/** -> Borrow Service, etc.
 * 2. AUTHENTICATION: Check JWT token before forwarding any request
 * 3. LOAD BALANCING: If multiple instances of Book Service exist, distribute traffic
 * 4. SINGLE ENTRY POINT: Security can be enforced in one place
 *
 * Flow: Client -> Gateway (8080) -> [JWT Check] -> Microservice
 */
@SpringBootApplication
public class ApiGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
        System.out.println("==============================================");
        System.out.println(" ARCHIVALIA - API Gateway STARTED");
        System.out.println(" All requests go through: http://localhost:8080");
        System.out.println(" Routes: /api/books, /api/borrow, /api/fine");
        System.out.println("==============================================");
    }
}
