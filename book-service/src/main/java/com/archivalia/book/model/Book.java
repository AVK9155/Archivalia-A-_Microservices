package com.archivalia.book.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * BOOK ENTITY - Represents a digital resource in Archivalia.
 *
 * This is a JPA Entity - Spring automatically creates a "books" table
 * in the H2 in-memory database based on this class.
 *
 * Each field maps to a database column.
 */
@Entity
@Table(name = "books")
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)  // Auto-increment ID
    private Long id;

    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Author is required")
    private String author;

    @NotBlank(message = "ISBN is required")
    @Column(unique = true)  // No two books with same ISBN
    private String isbn;

    @NotBlank(message = "Category is required")
    private String category;    // e.g., "Computer Science", "Mathematics"

    @NotBlank(message = "Type is required")
    private String type;        // e.g., "E-Book", "Research Paper", "Journal"

    private String description;

    @NotNull
    private Integer totalCopies;    // Total copies available in library

    @NotNull
    private Integer availableCopies;  // Copies currently not borrowed

    @Enumerated(EnumType.STRING)
    private BookStatus status;  // AVAILABLE, PARTIALLY_AVAILABLE, OUT_OF_STOCK

    // ---- Constructors ----
    public Book() {}

    public Book(String title, String author, String isbn, String category,
                String type, String description, Integer totalCopies) {
        this.title = title;
        this.author = author;
        this.isbn = isbn;
        this.category = category;
        this.type = type;
        this.description = description;
        this.totalCopies = totalCopies;
        this.availableCopies = totalCopies;
        this.status = BookStatus.AVAILABLE;
    }

    // ---- Getters & Setters ----
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getTotalCopies() { return totalCopies; }
    public void setTotalCopies(Integer totalCopies) { this.totalCopies = totalCopies; }

    public Integer getAvailableCopies() { return availableCopies; }
    public void setAvailableCopies(Integer availableCopies) {
        this.availableCopies = availableCopies;
        // Auto-update status based on copies
        if (availableCopies == 0) this.status = BookStatus.OUT_OF_STOCK;
        else if (availableCopies < totalCopies) this.status = BookStatus.PARTIALLY_AVAILABLE;
        else this.status = BookStatus.AVAILABLE;
    }

    public BookStatus getStatus() { return status; }
    public void setStatus(BookStatus status) { this.status = status; }

    /**
     * Enum representing availability states of a book.
     */
    public enum BookStatus {
        AVAILABLE,           // All copies available
        PARTIALLY_AVAILABLE, // Some copies borrowed
        OUT_OF_STOCK         // All copies borrowed
    }
}
