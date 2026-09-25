package com.archivalia.book.service;

import com.archivalia.book.model.Book;
import com.archivalia.book.repository.BookRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * BOOK SERVICE - Business logic layer.
 *
 * LAYERED ARCHITECTURE in Spring:
 * Controller (HTTP) -> Service (Business Logic) -> Repository (Database)
 *
 * Why separate Service from Repository?
 * - Service contains business rules (e.g., "can't borrow if no copies left")
 * - Repository only does database operations
 * - This separation makes code easier to test and maintain
 */
@Service
public class BookService {

    @Autowired
    private BookRepository bookRepository;

    /** Get all books in the catalog */
    public List<Book> getAllBooks() {
        return bookRepository.findAll();
    }

    /** Get a single book by its ID */
    public Optional<Book> getBookById(Long id) {
        return bookRepository.findById(id);
    }

    /** Add a new book to the catalog */
    public Book addBook(Book book) {
        book.setAvailableCopies(book.getTotalCopies());
        book.setStatus(Book.BookStatus.AVAILABLE);
        return bookRepository.save(book);
    }

    /** Update book details */
    public Book updateBook(Long id, Book updated) {
        Book existing = bookRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Book not found with id: " + id));
        existing.setTitle(updated.getTitle());
        existing.setAuthor(updated.getAuthor());
        existing.setCategory(updated.getCategory());
        existing.setType(updated.getType());
        existing.setDescription(updated.getDescription());
        return bookRepository.save(existing);
    }

    /** Search books by keyword (title, author, or category) */
    public List<Book> searchBooks(String keyword) {
        return bookRepository.searchBooks(keyword);
    }

    /** Get only available books */
    public List<Book> getAvailableBooks() {
        return bookRepository.findAvailableBooks();
    }

    /**
     * DECREASE available copies when a book is borrowed.
     * Called by Borrow Service via REST API.
     * Business Rule: Cannot borrow if availableCopies == 0.
     */
    public Book decreaseAvailability(Long bookId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new RuntimeException("Book not found with id: " + bookId));
        if (book.getAvailableCopies() <= 0) {
            throw new RuntimeException("No copies available for book: " + book.getTitle());
        }
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        return bookRepository.save(book);
    }

    /**
     * INCREASE available copies when a book is returned.
     * Called by Borrow Service via REST API.
     */
    public Book increaseAvailability(Long bookId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new RuntimeException("Book not found with id: " + bookId));
        if (book.getAvailableCopies() < book.getTotalCopies()) {
            book.setAvailableCopies(book.getAvailableCopies() + 1);
        }
        return bookRepository.save(book);
    }

    /** Delete a book from catalog (ADMIN only) */
    public void deleteBook(Long id) {
        bookRepository.deleteById(id);
    }

    /** Check if a book is available (returns true/false) */
    public boolean isAvailable(Long bookId) {
        return bookRepository.findById(bookId)
                .map(b -> b.getAvailableCopies() > 0)
                .orElse(false);
    }
}
