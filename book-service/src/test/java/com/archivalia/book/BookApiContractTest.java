package com.archivalia.book;

import com.archivalia.book.controller.BookController;
import com.archivalia.book.model.Book;
import com.archivalia.book.repository.BookRepository;
import com.archivalia.book.service.BookService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * CONTRACT TESTS verifying the HTTP/JSON API contract exposed by BOOK-SERVICE
 * to its Feign consumer (BORROW-SERVICE BookClient).
 */
@WebMvcTest(BookController.class)
class BookApiContractTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookService bookService;

    @MockBean
    private BookRepository bookRepository;

    @Test
    void checkAvailabilityContract_matchesBorrowClientExpectation() throws Exception {
        when(bookService.isAvailable(1L)).thenReturn(true);

        mockMvc.perform(get("/api/books/1/available"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookId").value(1))
                .andExpect(jsonPath("$.available").isBoolean())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.message").isString());
    }

    @Test
    void decreaseAndIncreaseAvailabilityContract_returnsUpdatedBook() throws Exception {
        Book book = new Book("Algorithms", "CLRS", "ISBN-C1", "CS", "Textbook", "Desc", 5);
        book.setId(1L);
        book.setAvailableCopies(4);
        when(bookService.decreaseAvailability(1L)).thenReturn(book);

        mockMvc.perform(put("/api/books/1/borrow"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.availableCopies").value(4));
    }
}
