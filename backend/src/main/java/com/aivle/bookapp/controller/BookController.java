package com.aivle.bookapp.controller;

import com.aivle.bookapp.dto.BookCreateRequest;
import com.aivle.bookapp.dto.BookResponse;
import com.aivle.bookapp.dto.BookUpdateRequest;
import com.aivle.bookapp.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 도서 REST API (API 명세서 BOOK-01 ~ BOOK-05)
 * 요청은 DTO 로 받고, 응답은 BookResponse 로 변환해 반환한다 (passwordHash 미노출).
 */
@RestController
@RequestMapping("/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    /** BOOK-01 전체 도서 조회 — 200 OK (없으면 빈 배열) */
    @GetMapping
    public ResponseEntity<List<BookResponse>> getBooks() {
        List<BookResponse> books = bookService.findAll().stream()
                .map(BookResponse::from)
                .toList();
        return ResponseEntity.ok(books);
    }

    /** BOOK-02 도서 상세 조회 — 200 OK / 404 Not Found */
    @GetMapping("/{id}")
    public ResponseEntity<BookResponse> getBook(@PathVariable String id) {
        return ResponseEntity.ok(BookResponse.from(bookService.findById(id)));
    }

    /** BOOK-03 신규 도서 등록 — 201 Created / 400 Bad Request */
    @PostMapping
    public ResponseEntity<BookResponse> createBook(@Valid @RequestBody BookCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BookResponse.from(bookService.create(request)));
    }

    /** BOOK-04 도서 부분 수정 (AI 표지 저장 포함) — 200 OK / 400 / 404 */
    @PatchMapping("/{id}")
    public ResponseEntity<BookResponse> updateBook(@PathVariable String id,
                                                   @Valid @RequestBody BookUpdateRequest request) {
        return ResponseEntity.ok(BookResponse.from(bookService.update(id, request)));
    }

    /** BOOK-05 도서 삭제 — 204 No Content / 404 Not Found */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable String id) {
        bookService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
