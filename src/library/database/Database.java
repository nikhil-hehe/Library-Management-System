package com.library.database;

import com.library.model.*;
import java.io.*;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class Database {
    private static final String BOOKS_FILE = "books.dat";
    private static final String USERS_FILE = "users.dat";
    private static final String RECORDS_FILE = "records.dat";
    
    private Map<String, Book> books;
    private Map<String, User> users;
    private Map<String, BorrowRecord> borrowRecords;
    
    private static Database instance;
    
    private Database() {
        books = new HashMap<>();
        users = new HashMap<>();
        borrowRecords = new HashMap<>();
        loadData();
        initializeSampleData();
    }
    
    public static synchronized Database getInstance() {
        if (instance == null) {
            instance = new Database();
        }
        return instance;
    }
    
    // Book CRUD Operations
    public void addBook(Book book) throws IllegalArgumentException {
        if (!book.validate()) {
            throw new IllegalArgumentException("Invalid book data");
        }
        books.put(book.getId(), book);
        saveBooks();
    }
    
    public void updateBook(Book book) throws IllegalArgumentException {
        if (!book.validate()) {
            throw new IllegalArgumentException("Invalid book data");
        }
        if (!books.containsKey(book.getId())) {
            throw new IllegalArgumentException("Book not found");
        }
        books.put(book.getId(), book);
        saveBooks();
    }
    
    public void deleteBook(String bookId) throws IllegalArgumentException {
        if (!books.containsKey(bookId)) {
            throw new IllegalArgumentException("Book not found");
        }
        // Check if book is currently borrowed
        for (BorrowRecord record : borrowRecords.values()) {
            if (record.getBookId().equals(bookId) && record.getReturnDate() == null) {
                throw new IllegalArgumentException("Cannot delete borrowed book");
            }
        }
        books.remove(bookId);
        saveBooks();
    }
    
    public Book getBook(String bookId) {
        return books.get(bookId);
    }
    
    public List<Book> getAllBooks() {
        return new ArrayList<>(books.values());
    }
    
    // User CRUD Operations
    public void addUser(User user) throws IllegalArgumentException {
        if (!user.validate()) {
            throw new IllegalArgumentException("Invalid user data");
        }
        users.put(user.getId(), user);
        saveUsers();
    }
    
    public void updateUser(User user) throws IllegalArgumentException {
        if (!user.validate()) {
            throw new IllegalArgumentException("Invalid user data");
        }
        if (!users.containsKey(user.getId())) {
            throw new IllegalArgumentException("User not found");
        }
        users.put(user.getId(), user);
        saveUsers();
    }
    
    public void deleteUser(String userId) throws IllegalArgumentException {
        if (!users.containsKey(userId)) {
            throw new IllegalArgumentException("User not found");
        }
        // Check if user has active borrows
        for (BorrowRecord record : borrowRecords.values()) {
            if (record.getUserId().equals(userId) && record.getReturnDate() == null) {
                throw new IllegalArgumentException("Cannot delete user with active borrows");
            }
        }
        users.remove(userId);
        saveUsers();
    }
    
    public User getUser(String userId) {
        return users.get(userId);
    }
    
    public List<User> getAllUsers() {
        return new ArrayList<>(users.values());
    }
    
    // BorrowRecord Operations
    public void addBorrowRecord(BorrowRecord record) throws IllegalArgumentException {
        if (!record.validate()) {
            throw new IllegalArgumentException("Invalid borrow record data");
        }
        Book book = books.get(record.getBookId());
        if (book == null) {
            throw new IllegalArgumentException("Book not found");
        }
        if (!book.isAvailable()) {
            throw new IllegalArgumentException("Book is not available");
        }
        if (!users.containsKey(record.getUserId())) {
            throw new IllegalArgumentException("User not found");
        }
        
        borrowRecords.put(record.getRecordId(), record);
        book.setAvailable(false);
        saveAll();
    }
    
    public void returnBook(String recordId) throws IllegalArgumentException {
        BorrowRecord record = borrowRecords.get(recordId);
        if (record == null) {
            throw new IllegalArgumentException("Borrow record not found");
        }
        if (record.getReturnDate() != null) {
            throw new IllegalArgumentException("Book already returned");
        }
        
        record.setReturnDate(LocalDate.now());
        record.calculateFine();
        
        Book book = books.get(record.getBookId());
        if (book != null) {
            book.setAvailable(true);
        }
        
        saveAll();
    }
    
    public List<BorrowRecord> getAllBorrowRecords() {
        return new ArrayList<>(borrowRecords.values());
    }
    
    public List<BorrowRecord> getActiveBorrowRecords() {
        return borrowRecords.values().stream()
            .filter(r -> r.getReturnDate() == null)
            .collect(Collectors.toList());
    }
    
    public List<BorrowRecord> getOverdueRecords() {
        return borrowRecords.values().stream()
            .filter(BorrowRecord::isOverdue)
            .collect(Collectors.toList());
    }
    
    // File I/O Operations
    private void saveBooks() {
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new FileOutputStream(BOOKS_FILE))) {
            oos.writeObject(books);
        } catch (IOException e) {
            System.err.println("Error saving books: " + e.getMessage());
        }
    }
    
    private void saveUsers() {
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new FileOutputStream(USERS_FILE))) {
            oos.writeObject(users);
        } catch (IOException e) {
            System.err.println("Error saving users: " + e.getMessage());
        }
    }
    
    private void saveRecords() {
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new FileOutputStream(RECORDS_FILE))) {
            oos.writeObject(borrowRecords);
        } catch (IOException e) {
            System.err.println("Error saving records: " + e.getMessage());
        }
    }
    
    private void saveAll() {
        saveBooks();
        saveUsers();
        saveRecords();
    }
    
    @SuppressWarnings("unchecked")
    private void loadData() {
        try (ObjectInputStream ois = new ObjectInputStream(
                new FileInputStream(BOOKS_FILE))) {
            books = (Map<String, Book>) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            books = new HashMap<>();
        }
        
        try (ObjectInputStream ois = new ObjectInputStream(
                new FileInputStream(USERS_FILE))) {
            users = (Map<String, User>) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            users = new HashMap<>();
        }
        
        try (ObjectInputStream ois = new ObjectInputStream(
                new FileInputStream(RECORDS_FILE))) {
            borrowRecords = (Map<String, BorrowRecord>) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            borrowRecords = new HashMap<>();
        }
    }
    
    private void initializeSampleData() {
        if (books.isEmpty()) {
            try {
                addBook(new Book("B001", "The Great Gatsby", "F. Scott Fitzgerald", "Fiction", 1925));
                addBook(new Book("B002", "To Kill a Mockingbird", "Harper Lee", "Fiction", 1960));
                addBook(new Book("B003", "1984", "George Orwell", "Science Fiction", 1949));
                addBook(new Book("B004", "Pride and Prejudice", "Jane Austen", "Romance", 1813));
                addBook(new Book("B005", "The Catcher in the Rye", "J.D. Salinger", "Fiction", 1951));
            } catch (IllegalArgumentException e) {
                System.err.println("Error initializing sample books: " + e.getMessage());
            }
        }
        
        if (users.isEmpty()) {
            try {
                addUser(new User("U001", "John Doe", "john.doe@email.com", "1234567890"));
                addUser(new User("U002", "Jane Smith", "jane.smith@email.com", "9876543210"));
                addUser(new User("U003", "Bob Johnson", "bob.johnson@email.com", "5555555555"));
            } catch (IllegalArgumentException e) {
                System.err.println("Error initializing sample users: " + e.getMessage());
            }
        }
    }
}
