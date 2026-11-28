package com.archivalia.book;

import com.archivalia.book.model.Book;
import com.archivalia.book.repository.BookRepository;
import com.archivalia.book.service.BookService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * UNIT TESTS for BookService business logic (no Spring context, mocked repository).
 */
@ExtendWith(MockitoExtension.class)
class BookServiceUnitTest {

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private BookService bookService;

    @Test
    void addBook_setsAvailableCopiesAndStatus() {
        Book input = new Book("SOA Guide", "Damu", "ISBN-U1", "CS", "Textbook", "Desc", 4);
        when(bookRepository.save(any(Book.class))).thenAnswer(inv -> inv.getArgument(0));

        Book saved = bookService.addBook(input);

        assertEquals(4, saved.getAvailableCopies());
        assertEquals(Book.BookStatus.AVAILABLE, saved.getStatus());
        verify(bookRepository, times(1)).save(input);
    }

    @Test
    void decreaseAvailability_reducesCopyCount() {
        Book book = new Book("SOA Guide", "Damu", "ISBN-U2", "CS", "Textbook", "Desc", 3);
        book.setId(1L);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(bookRepository.save(any(Book.class))).thenAnswer(inv -> inv.getArgument(0));

        Book updated = bookService.decreaseAvailability(1L);

        assertEquals(2, updated.getAvailableCopies());
        assertEquals(Book.BookStatus.PARTIALLY_AVAILABLE, updated.getStatus());
    }

    @Test
    void decreaseAvailability_throwsWhenOutOfStock() {
        Book book = new Book("SOA Guide", "Damu", "ISBN-U3", "CS", "Textbook", "Desc", 1);
        book.setAvailableCopies(0);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));

        assertThrows(RuntimeException.class, () -> bookService.decreaseAvailability(1L));
    }

    @Test
    void increaseAvailability_restoresCopyCount() {
        Book book = new Book("SOA Guide", "Damu", "ISBN-U4", "CS", "Textbook", "Desc", 3);
        book.setAvailableCopies(2);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(bookRepository.save(any(Book.class))).thenAnswer(inv -> inv.getArgument(0));

        Book updated = bookService.increaseAvailability(1L);

        assertEquals(3, updated.getAvailableCopies());
        assertEquals(Book.BookStatus.AVAILABLE, updated.getStatus());
    }
}
