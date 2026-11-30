package com.library;

import com.library.domain.model.Book;
import com.library.repository.JdbcLibraryRepository;
import com.library.service.LibraryCli;
import com.library.service.LibraryService;
import com.library.service.NioFileStorage;

import java.nio.file.Path;

public class LibraryApplication {
    static void main(String[] args) {
        var jdbcRepository = new JdbcLibraryRepository("jdbc:h2:./data/library_db", "user", "");
        var fileStorage = new NioFileStorage(Path.of("data", "audit.log"));
        var libraryService = new LibraryService(jdbcRepository, fileStorage);

        if (libraryService.searchBooks("", false).isEmpty()) {
            libraryService.addBook(new Book("978-0134685991", "Java Programming", "John Doe", "Tech", 3, 3));
            libraryService.addBook(new Book("978-0441172719", "JavaScript for dummies", "Frank Herbert", "Tech", 2, 2));
        }

        new LibraryCli(libraryService).run();
    }
}
