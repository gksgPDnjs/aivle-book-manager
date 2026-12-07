package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.dto.BookCreateRequest;
import com.aivle.bookapp.dto.BookUpdateRequest;
import com.aivle.bookapp.repository.BookRepository;
import com.aivle.bookapp.exception.BookNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookService {

    // 목록 정렬: 최신 등록순, 같으면 id 오름차순 (API 명세 BOOK-01)
    private static final Sort LIST_ORDER =
            Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"));

    private final BookRepository bookRepository;

    // BOOK-01: 전체 도서 조회
    public List<Book> findAll() {
        return bookRepository.findAll(LIST_ORDER);
    }

    // BOOK-02: 개별 도서 조회
    public Book findById(String id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    // BOOK-03: 도서 등록
    // TODO(2단계): password bcrypt 해시 저장 / TODO(4단계): genre 자동 분류
    @Transactional
    public Book create(BookCreateRequest request) {
        Book book = new Book();
        book.setTitle(request.getTitle().trim());
        book.setAuthor(request.getAuthor().trim());
        book.setContent(request.getContent());
        book.setGenre(blankToNull(request.getGenre()));
        book.setCoverImageUrl(blankToNull(request.getCoverImageUrl()));
        book.setIsFavorite(Boolean.TRUE.equals(request.getIsFavorite()));

        return bookRepository.save(book);
    }

    // BOOK-04: 도서 부분 수정 (요청에 포함된 필드만 변경)
    @Transactional
    public Book update(String id, BookUpdateRequest request) {
        Book book = findById(id);

        if (request.has("title")) {
            book.setTitle(request.getTitle().trim());
        }

        if (request.has("author")) {
            book.setAuthor(request.getAuthor().trim());
        }

        if (request.has("content")) {
            book.setContent(request.getContent());
        }

        // genre / coverImageUrl 은 null 또는 "" 로 보내면 비움
        if (request.has("genre")) {
            book.setGenre(blankToNull(request.getGenre()));
        }

        if (request.has("coverImageUrl")) {
            book.setCoverImageUrl(blankToNull(request.getCoverImageUrl()));
        }

        return bookRepository.save(book);
    }

    // BOOK-05: 도서 삭제
    @Transactional
    public void delete(String id) {
        Book book = findById(id);
        bookRepository.delete(book);
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
