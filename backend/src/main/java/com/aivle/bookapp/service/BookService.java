
package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.repository.BookRepository;
import com.aivle.bookapp.exception.BookNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookService {

    private final BookRepository bookRepository;
    private final GenreClassifierService genreClassifierService;

    // BOOK-01: 전체 도서 조회
    public List<Book> findAll() {
        return bookRepository.findAll();
    }

    // BOOK-02: 개별 도서 조회
    public Book findById(String id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    // BOOK-03: 기존 도서 등록
    @Transactional
    public Book create(Book book) {
        return bookRepository.save(book);
    }

    // BOOK-03: AI 분야 분류를 포함한 도서 등록
    @Transactional
    public Book create(Book book, String apiKey) {

        String genre = genreClassifierService.classify(book, apiKey);

        book.setGenre(genre);

        return bookRepository.save(book);
    }

    // BOOK-04: 도서 부분 수정
    @Transactional
    public Book update(String id, Book request) {
        Book book = findById(id);

        if (request.getTitle() != null) {
            book.setTitle(request.getTitle());
        }

        if (request.getContent() != null) {
            book.setContent(request.getContent());
        }

        if (request.getCoverImageUrl() != null) {
            book.setCoverImageUrl(request.getCoverImageUrl());
        }

        return bookRepository.save(book);
    }

    // BOOK-05: 도서 삭제
    @Transactional
    public void delete(String id) {
        Book book = findById(id);
        bookRepository.delete(book);
    }
}
