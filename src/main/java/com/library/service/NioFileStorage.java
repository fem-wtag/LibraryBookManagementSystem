package com.library.service;

import com.library.domain.model.Book;
import com.library.exception.LibraryException;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

public class NioFileStorage implements FileStorageManager {

    private final Path auditLogPath;

    public NioFileStorage(Path auditLogPath) {
        this.auditLogPath = auditLogPath;
    }

    @Override
    public void writeBooksToFile(String filePath, List<Book> books) {
        Path path = Path.of(filePath);

        try{
            if (path.getParent() != null) Files.createDirectories(path.getParent());

            try (BufferedWriter writer = Files.newBufferedWriter(path)) {
                writer.write("isbn, title, author, genre, totalCopies, availableCopies");
                writer.newLine();
                for (Book b : books) {
                    writer.write("%s, %s, %s, %s, %d, %d".formatted(
                            b.isbn(), b.title(), b.author(), b.genre(), b.totalCopies(), b.availableCopies()
                    ));
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            throw new LibraryException(LibraryException.ErrorType.STORAGE_ERROR, "Could not export CSV to " + filePath, e);
        }
    }

    @Override
    public List<Book> readBooksFromFile(String filePath) {
        Path path = Path.of(filePath);

        try (Stream<String> lines = Files.lines(path)) {
            return lines
                    .skip(1)
                    .filter(line -> !line.isBlank())
                    .map(line -> {
                        String[] cols = line.split(",");
                        return new Book(
                                cols[0].trim(),
                                cols[1].trim(),
                                cols[2].trim(),
                                cols[3].trim(),
                                Integer.parseInt(cols[4].trim()),
                                Integer.parseInt(cols[5].trim())
                        );
                    })
                    .toList();
        } catch (IOException | RuntimeException e) {
            throw new LibraryException(LibraryException.ErrorType.STORAGE_ERROR, "Could not import CSV from " + filePath, e);
        }
    }
}
