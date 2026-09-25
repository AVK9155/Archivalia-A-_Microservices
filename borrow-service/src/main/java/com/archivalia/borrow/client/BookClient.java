package com.archivalia.borrow.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

import java.util.Map;

/**
 * BOOK SERVICE FEIGN CLIENT - How Borrow Service talks to Book Service.
 *
 * WHAT IS FEIGN?
 * Normally to call another service you'd write:
 *   RestTemplate template = new RestTemplate();
 *   template.getForObject("http://book-service/api/books/1", Book.class);
 *
 * With Feign, you just declare an interface:
 *   @FeignClient(name = "BOOK-SERVICE")  <- Eureka finds this service by name
 *   interface BookClient {
 *       @GetMapping("/api/books/{id}")
 *       BookResponse getBook(@PathVariable Long id);
 *   }
 *
 * Spring generates the HTTP client automatically! No boilerplate code.
 * Eureka handles service discovery - no hardcoded URLs needed.
 */
@FeignClient(name = "BOOK-SERVICE")  // "BOOK-SERVICE" matches spring.application.name in book-service
public interface BookClient {

    /**
     * Check if a book is available before borrowing.
     * Calls: GET http://BOOK-SERVICE/api/books/{bookId}/available
     */
    @GetMapping("/api/books/{bookId}/available")
    Map<String, Object> checkAvailability(@PathVariable Long bookId);

    /**
     * Decrease available copies when user borrows a book.
     * Calls: PUT http://BOOK-SERVICE/api/books/{bookId}/borrow
     */
    @PutMapping("/api/books/{bookId}/borrow")
    Map<String, Object> decreaseAvailability(@PathVariable Long bookId);

    /**
     * Increase available copies when user returns a book.
     * Calls: PUT http://BOOK-SERVICE/api/books/{bookId}/return
     */
    @PutMapping("/api/books/{bookId}/return")
    Map<String, Object> increaseAvailability(@PathVariable Long bookId);
}
