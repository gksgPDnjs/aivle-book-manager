package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.repository.BookRepository;
import com.aivle.bookapp.exception.BookNotFoundException;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookService {

    private final BookRepository bookRepository;

    // BOOK-01: 전체 도서 조회
    public List<Book> getAllBooks() {
        return bookRepository.findAll();
    }

    // BOOK-02: 도서 상세 조회
    public Book getBookById(String id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    // BOOK-03: 신규 도서 등록
    @Transactional
    public Book createBook(Book book) {

        book.setId(UUID.randomUUID().toString());

        OffsetDateTime now = OffsetDateTime.now();

        book.setCreatedAt(now);
        book.setUpdatedAt(now);

        return bookRepository.save(book);
    }

    // BOOK-04: 도서 부분 수정
    @Transactional
    public Book updateBook(String id, Book request) {

        Book book = getBookById(id);

        if (request.getTitle() != null) {
            book.setTitle(request.getTitle());
        }

        if (request.getContent() != null) {
            book.setContent(request.getContent());
        }

        if (request.getCoverImageUrl() != null) {
            book.setCoverImageUrl(request.getCoverImageUrl());
        }

        book.setUpdatedAt(OffsetDateTime.now());

        return bookRepository.save(book);
    }

    // BOOK-05: 도서 삭제
    @Transactional
    public void deleteBook(String id) {

        Book book = getBookById(id);

        bookRepository.delete(book);
    }
}