package com.library.application;

import com.library.domain.model.Book;
import com.library.domain.model.Loan;
import com.library.exception.LibraryException;
import com.library.repository.LibraryRepository;
import com.library.service.FileStorageManager;
import com.library.service.LibraryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class LibraryServiceTest {

    @Mock
    private LibraryRepository repository;

    @Mock
    private FileStorageManager fileStorageManager;

    private LibraryService libraryService;

    @BeforeEach
    void setUp() {
        libraryService = new LibraryService(repository, fileStorageManager);
    }

    @Test
    void borrowBook_decrementsAvailableCopies() {
        Book book = new Book("111", "Clean Code", "Robert Martin", "Tech", 2, 2);
        when(repository.findBookByIsbn("111")).thenReturn(Optional.of(book));

        Loan loan = libraryService.borrowBook("111", "Bob", 14);

        assertEquals("111", loan.isbn());
        assertEquals("Bob", loan.borrowerName());
        verify(repository).saveBook(argThat(b -> b.availableCopies() == 1));
        verify(repository).saveLoan(any(Loan.class));
    }

    @Test
    void borrowBook_throwsExceptionWhenOutOfStock() {
        Book emptyBook = new Book("111", "Clean Code", "Robert Martin", "Tech", 2, 0);
        when(repository.findBookByIsbn("111")).thenReturn(Optional.of(emptyBook));

        LibraryException ex = assertThrows(
                LibraryException.class,
                () -> libraryService.borrowBook("111", "Bob", 14)
        );

        assertEquals(LibraryException.ErrorType.UNAVAILABLE, ex.getErrorType());
        verify(repository, never()).saveLoan(any());
    }

    @Test
    void returnBook_restoresCopyAndCalculatesFine() {
        Loan overdueLoan = new Loan ("LN-1", "111", "Bob",
                LocalDate.now().minusDays(18), LocalDate.now().minusDays(4), false);
        Book book = new Book("111", "Testing", "Frank Herbert", "Tech", 2, 1);

        when(repository.findLoanById("LN-1")).thenReturn(Optional.of(overdueLoan));
        when(repository.findBookByIsbn("111")).thenReturn(Optional.of(book));

        Loan returned = libraryService.returnBook("LN-1");

        assertTrue(returned.returned());
        assertEquals(2.00, returned.calculateFine(LocalDate.now()), 0.01);
        verify(repository).saveBook(argThat(b -> b.availableCopies() == 2));
    }

    @Test
    void searchAndGrouping_UseOfStreams() {
        when(repository.findAllBooks()).thenReturn(List.of(
                new Book("1", "Java Basics", "Mosh", "Tech", 2, 0),
                new Book("2", "Java Advanced", "Telusko", "Tech", 3, 2),
                new Book("3", "Testing", "Frank ", "Tech", 1, 1)
        ));

        List<Book> availableJavaBooks = libraryService.searchBooks("Java", true);

        assertEquals(1, availableJavaBooks.size());
        assertEquals("Java Advanced", availableJavaBooks.getFirst().title());
    }

    @Test
    void customException_preservesSqlCasualChain() {
        SQLException sqlCause = new SQLException("Connection refused");
        when(repository.findAllBooks()).thenThrow(
                new LibraryException(LibraryException.ErrorType.STORAGE_ERROR, "DB read failed", sqlCause)
        );

        LibraryException thrown = assertThrows(
                LibraryException.class,
                () -> libraryService.searchBooks("Java", false)
        );

        assertSame(sqlCause, thrown.getCause());
        assertTrue(thrown.getFullCasualChain().contains("SQLException: Connection refused"));
    }
}
