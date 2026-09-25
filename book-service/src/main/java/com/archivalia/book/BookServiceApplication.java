package com.archivalia.book;

import com.archivalia.book.model.Book;
import com.archivalia.book.repository.BookRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;

/**
 * BOOK SERVICE - Main application class.
 *
 * @EnableDiscoveryClient registers this service with Eureka on startup.
 * CommandLineRunner loads sample data so we have something to demo.
 */
@SpringBootApplication
@EnableDiscoveryClient  // Register with Eureka server
public class BookServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(BookServiceApplication.class, args);
        System.out.println("==============================================");
        System.out.println(" ARCHIVALIA - Book Service STARTED on port 8081");
        System.out.println(" H2 Console: http://localhost:8081/h2-console");
        System.out.println(" Books API: http://localhost:8081/api/books");
        System.out.println(" Auth API:  http://localhost:8081/api/auth/login");
        System.out.println("==============================================");
    }

    /**
     * Load sample books into the database on startup for demonstration.
     */
    @Bean
    public CommandLineRunner loadSampleData(BookRepository repo) {
        return args -> {
            repo.save(new Book("Introduction to Algorithms", "Cormen et al.", "978-0262033848",
                    "Computer Science", "Textbook",
                    "Comprehensive algorithms textbook covering data structures, sorting, graph algorithms", 5));

            repo.save(new Book("Design Patterns", "Gang of Four", "978-0201633610",
                    "Software Engineering", "Textbook",
                    "Classic book on object-oriented design patterns", 3));

            repo.save(new Book("Microservices Patterns", "Chris Richardson", "978-1617294549",
                    "Software Architecture", "E-Book",
                    "Patterns and best practices for microservices architecture", 4));

            repo.save(new Book("Spring Boot in Action", "Craig Walls", "978-1617292545",
                    "Computer Science", "E-Book",
                    "Complete guide to building Spring Boot applications", 6));

            repo.save(new Book("Clean Code", "Robert C. Martin", "978-0132350884",
                    "Software Engineering", "Textbook",
                    "Best practices for writing clean, maintainable code", 2));

            repo.save(new Book("Database Design for Mere Mortals", "Michael Hernandez", "978-0321884497",
                    "Database", "Textbook",
                    "Relational database design from scratch", 4));

            System.out.println(">>> Sample book data loaded (6 books)");
        };
    }
}
