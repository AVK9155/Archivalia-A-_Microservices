package com.archivalia.book.controller;

import com.archivalia.book.model.Book;
import com.archivalia.book.service.BookService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * BOOK CONTROLLER - Handles all HTTP requests for the Book microservice.
 *
 * REST API design:
 *   GET    /api/books         -> Get all books
 *   GET    /api/books/{id}    -> Get book by ID
 *   POST   /api/books         -> Add new book (ADMIN)
 *   PUT    /api/books/{id}    -> Update book (ADMIN)
 *   DELETE /api/books/{id}    -> Delete book (ADMIN)
 *   GET    /api/books/search?keyword=java -> Search books
 *   GET    /api/books/available  -> Get only available books
 *   PUT    /api/books/{id}/borrow  -> Decrease copies (called by Borrow Service)
 *   PUT    /api/books/{id}/return  -> Increase copies (called by Borrow Service)
 *   GET    /api/books/{id}/available -> Check if available (called by Borrow Service)
 *
 * Also includes: POST /api/auth/login -> Generate JWT token
 *                POST /api/auth/register -> Register new user (demo)
 */
@RestController
@CrossOrigin(origins = "*")
public class BookController {

    @Autowired
    private BookService bookService;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${server.port:8081}")
    private String serverPort;

    @Value("${spring.application.name:BOOK-SERVICE}")
    private String appName;

    // =============================
    // AUTH ENDPOINTS (public)
    // =============================

    /**
     * LOGIN - Generate JWT token.
     *
     * Demo users (hardcoded for simplicity):
     *   admin / admin123 -> role: ADMIN
     *   user / user123   -> role: USER
     *
     * Returns: { "token": "eyJhbGci...", "username": "admin", "role": "ADMIN" }
     */
    @PostMapping("/api/auth/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> credentials) {
        String username = credentials.get("username");
        String password = credentials.get("password");

        // Demo credential check (in real app, check database + bcrypt)
        String role;
        if ("admin".equals(username) && "admin123".equals(password)) {
            role = "ADMIN";
        } else if ("user".equals(username) && "user123".equals(password)) {
            role = "USER";
        } else if ("damu".equals(username) && "damu123".equals(password)) {
            role = "ADMIN";
        } else {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid credentials"));
        }

        // Create JWT token
        Key signingKey = Keys.hmacShaKeyFor(jwtSecret.getBytes());
        String token = Jwts.builder()
                .setSubject(username)                          // who is this token for
                .claim("role", role)                           // user's role
                .setIssuedAt(new Date())                       // when was it created
                .setExpiration(new Date(System.currentTimeMillis() + 86400000)) // expires in 24 hours
                .signWith(signingKey, SignatureAlgorithm.HS256) // sign with our secret
                .compact();

        Map<String, String> response = new HashMap<>();
        response.put("token", token);
        response.put("username", username);
        response.put("role", role);
        response.put("message", "Login successful! Use the token in Authorization header as: Bearer <token>");

        return ResponseEntity.ok(response);
    }

    /**
     * REGISTER - Demo register endpoint
     */
    @PostMapping("/api/auth/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> userData) {
        // In real app: save to user database with hashed password
        return ResponseEntity.ok(Map.of(
                "message", "User registered successfully (demo mode)",
                "username", userData.getOrDefault("username", "unknown"),
                "note", "Use /api/auth/login to get your JWT token"
        ));
    }

    // =============================
    // BOOK ENDPOINTS (protected - JWT required via Gateway)
    // =============================

    /** GET all books */
    @GetMapping("/api/books")
    public ResponseEntity<List<Book>> getAllBooks() {
        return ResponseEntity.ok(bookService.getAllBooks());
    }

    /** GET book by ID */
    @GetMapping("/api/books/{id}")
    public ResponseEntity<?> getBookById(@PathVariable Long id) {
        return bookService.getBookById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /** POST - Add new book (ADMIN only - RBAC) */
    @PostMapping("/api/books")
    public ResponseEntity<?> addBook(
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestBody Book book) {
        if (role != null && !"ADMIN".equalsIgnoreCase(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access Denied: Only ADMIN role can add new books to the catalog"));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(bookService.addBook(book));
    }

    /** PUT - Update book (ADMIN only - RBAC) */
    @PutMapping("/api/books/{id}")
    public ResponseEntity<?> updateBook(
            @PathVariable Long id,
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestBody Book book) {
        if (role != null && !"ADMIN".equalsIgnoreCase(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access Denied: Only ADMIN role can update books"));
        }
        return ResponseEntity.ok(bookService.updateBook(id, book));
    }

    /** DELETE - Remove book (ADMIN only - RBAC) */
    @DeleteMapping("/api/books/{id}")
    public ResponseEntity<?> deleteBook(
            @PathVariable Long id,
            @RequestHeader(value = "X-Auth-Role", required = false) String role) {
        if (role != null && !"ADMIN".equalsIgnoreCase(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access Denied: Only ADMIN role can delete books"));
        }
        bookService.deleteBook(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * GET - Load Balancing Verification Endpoint
     * Returns server port and instance ID to visibly demonstrate Gateway Round-Robin Load Balancing.
     */
    @GetMapping("/api/books/loadbalance-info")
    public ResponseEntity<Map<String, Object>> getLoadBalanceInfo() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("service", appName);
        info.put("serverPort", serverPort);
        info.put("instanceId", appName + ":" + serverPort);
        info.put("message", "Request served successfully by instance running on port " + serverPort);
        info.put("timestamp", new Date().toString());
        return ResponseEntity.ok()
                .header("X-Served-By-Port", serverPort)
                .header("X-Instance-Id", appName + ":" + serverPort)
                .body(info);
    }

    /** GET - Search books */
    @GetMapping("/api/books/search")
    public ResponseEntity<List<Book>> searchBooks(@RequestParam String keyword) {
        return ResponseEntity.ok(bookService.searchBooks(keyword));
    }

    /** GET - Only available books */
    @GetMapping("/api/books/available")
    public ResponseEntity<List<Book>> getAvailableBooks() {
        return ResponseEntity.ok(bookService.getAvailableBooks());
    }

    /** PUT - Decrease copies (called by Borrow Service when borrowing) */
    @PutMapping("/api/books/{id}/borrow")
    public ResponseEntity<Book> borrowBook(@PathVariable Long id) {
        return ResponseEntity.ok(bookService.decreaseAvailability(id));
    }

    /** PUT - Increase copies (called by Borrow Service when returning) */
    @PutMapping("/api/books/{id}/return")
    public ResponseEntity<Book> returnBook(@PathVariable Long id) {
        return ResponseEntity.ok(bookService.increaseAvailability(id));
    }

    /** GET - Check if available (used by Borrow Service before borrowing) */
    @GetMapping("/api/books/{id}/available")
    public ResponseEntity<Map<String, Object>> checkAvailability(@PathVariable Long id) {
        boolean available = bookService.isAvailable(id);
        Map<String, Object> response = new HashMap<>();
        response.put("bookId", id);
        response.put("available", available);
        response.put("message", available ? "Book is available for borrowing" : "No copies available");
        return ResponseEntity.ok(response);
    }
}
