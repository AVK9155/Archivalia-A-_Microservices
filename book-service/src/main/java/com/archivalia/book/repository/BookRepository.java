package com.archivalia.book.repository;

import com.archivalia.book.model.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * BOOK REPOSITORY - Database access layer.
 *
 * WHAT IS A REPOSITORY?
 * Spring Data JPA automatically implements this interface.
 * You just declare what methods you need, Spring generates the SQL.
 *
 * JpaRepository<Book, Long> gives us FREE methods like:
 *   - findAll() -> SELECT * FROM books
 *   - findById(id) -> SELECT * FROM books WHERE id = ?
 *   - save(book) -> INSERT or UPDATE
 *   - deleteById(id) -> DELETE FROM books WHERE id = ?
 *
 * We just add CUSTOM queries below.
 */
@Repository
public interface BookRepository extends JpaRepository<Book, Long> {

    // Find books by category (e.g., all "Computer Science" books)
    List<Book> findByCategory(String category);

    // Find books by type (e.g., all "Research Paper" books)
    List<Book> findByType(String type);

    // Search by title containing a keyword (case-insensitive)
    List<Book> findByTitleContainingIgnoreCase(String keyword);

    // Find by ISBN (unique identifier)
    Optional<Book> findByIsbn(String isbn);

    // Find all available books (copies > 0)
    @Query("SELECT b FROM Book b WHERE b.availableCopies > 0")
    List<Book> findAvailableBooks();

    // Search by title OR author OR category
    @Query("SELECT b FROM Book b WHERE LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "OR LOWER(b.author) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "OR LOWER(b.category) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<Book> searchBooks(String keyword);
}
