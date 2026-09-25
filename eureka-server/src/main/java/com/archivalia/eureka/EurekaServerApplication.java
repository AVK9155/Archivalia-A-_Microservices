package com.archivalia.eureka;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * EUREKA SERVER - The "Phone Book" of our microservices.
 *
 * WHY DO WE NEED THIS?
 * In a microservices system, services need to talk to each other.
 * But we cannot hardcode IPs like "call Book Service at 192.168.1.5:8081"
 * because IPs change (especially in cloud/Docker).
 *
 * Eureka solves this:
 * 1. Every microservice REGISTERS itself here on startup (like signing into a phonebook)
 * 2. When Borrow Service needs to call Book Service, it ASKS Eureka for Book Service's address
 * 3. Eureka returns the current address - no hardcoding needed!
 *
 * Dashboard: http://localhost:8761
 */
@SpringBootApplication
@EnableEurekaServer  // This ONE annotation turns this app into a Eureka Server
public class EurekaServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(EurekaServerApplication.class, args);
        System.out.println("==============================================");
        System.out.println(" ARCHIVALIA - Eureka Discovery Server STARTED");
        System.out.println(" Dashboard: http://localhost:8761");
        System.out.println("==============================================");
    }
}
