package com.library.service;

import com.library.domain.model.Book;
import com.library.domain.model.Loan;
import com.library.exception.LibraryException;

import java.time.LocalDate;
import java.util.Scanner;

public class LibraryCli {

    private final LibraryManager library;
    private final Scanner scanner = new Scanner(System.in);

    public LibraryCli(LibraryManager library) {
        this.library = library;
    }

    public void run() {
        boolean isActive = true;
        while (isActive) {
            printMenu();
            String choice = scanner.nextLine().trim();

            try {
                isActive = switch (choice) {
                    case "1" -> { addBookFlow(); yield true; }
                    case "2" -> { searchBooksFlow(); yield true; }
                    case "3" -> { borrowBookFlow(); yield true; }
                    case "4" -> { returnBookFlow(); yield true; }
                    case "5" -> { overdueLoansFlow(); yield true; }
                    case "6" -> { exportCsvFlow(); yield true; }
                    case "7" -> { importCsvFlow(); yield true; }
                    case "0" -> { System.out.println("Goodbye!"); yield false; }
                    default -> { System.out.println("Invalid choice."); yield true; }
                };
            } catch (LibraryException e) {
                System.err.println("\nERROR: " + e.getFullCasualChain());
            } catch (IllegalArgumentException e) {
                System.err.println("\nINVALID INPUT: " + e.getMessage());
            }
        }
    }

    private void printMenu() {
        System.out.println("""
                === LIBRARY MANAGEMENT SYSTEM ===
                1. Add Book / Stock
                2. Search Books
                3. Borrow Book
                4. Return Book
                5. View Overdue Loans
                6. Export Catalog to CSV
                7. Import Catalog from CSV
                0. Exit
                Choose an option:\s""");
    }

    private void addBookFlow() {
        System.out.print("ISBN: ");
        String isbn = scanner.nextLine().trim();
        System.out.print("Title: ");
        String title = scanner.nextLine().trim();
        System.out.print("Author: ");
        String author = scanner.nextLine().trim();
        System.out.print("Genre: ");
        String genre = scanner.nextLine().trim();
        System.out.print("Copies: ");
        int copies = Integer.parseInt(scanner.nextLine().trim());

        Book saved = library.addBook(new Book(isbn, title, author, genre, copies, copies));
        System.out.println("Saved: " + saved.title() + " | Status: " + saved.availableLabel());
    }

    public void searchBooksFlow() {
        System.out.print("Search keyword (leave blank for all): ");
        String keyword = scanner.nextLine();
        System.out.print("Only available books? (y/n): ");
        boolean onlyAvailable = scanner.nextLine().trim().equalsIgnoreCase("y");

        var books = library.searchBooks(keyword, onlyAvailable);
        if (books.isEmpty()) {
            System.out.println("No matching books found. ");
            return;
        }
        books.forEach(b -> System.out.printf("[%s] %s by %s (%s) -> %s%n",
                b.isbn(), b.title(), b.author(), b.genre(), b.availableLabel()));
    }

    public void borrowBookFlow() {
        System.out.print("ISBN to borrow: ");
        String isbn = scanner.nextLine().trim();
        System.out.print("Borrower name: ");
        String name = scanner.nextLine().trim();

        Loan loan = library.borrowBook(isbn, name, 14);
        System.out.printf("Borrowed! Loan Id: %s | Due Date: %s%n", loan.loanId(), loan.dueDate());
    }

    public void returnBookFlow() {
        System.out.print("Loan Id to return: ");
        String loanId = scanner.nextLine().trim();

        Loan returned = library.returnBook(loanId);
        double fine = returned.calculateFine(LocalDate.now());
        System.out.printf("Returned Loan %s | Late Fine: %.2f\n", returned.loanId(), fine);
    }

    public void overdueLoansFlow() {
        var overdue = library.getOverdueLoans();
        if (overdue.isEmpty()) {
            System.out.println("No overdue loans.");
            return;
        }
        overdue.forEach(l -> System.out.printf("Loan %s | ISBN: %s | Borrower: %s | Due: %s | Fine: $%.2f%n",
                l.loanId(), l.isbn(), l.borrowDate(), l.dueDate(), l.calculateFine(LocalDate.now())));
    }

    public void exportCsvFlow() {
        System.out.print("CSV path (e.g. data/books.csv): ");
        String path = scanner.nextLine().trim();
        library.exportCatalogCsv(path);
        System.out.println("Exported to " + path);
    }

    public void importCsvFlow() {
        System.out.print("CSV path to import: ");
        String path = scanner.nextLine().trim();
        int count = library.importCatalogCsv(path);
        System.out.println("Imported " + count + " books.");
    }
}
