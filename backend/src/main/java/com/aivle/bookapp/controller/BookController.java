package com.aivle.bookapp.controller;

import com.aivle.bookapp.dto.BookCreateRequest;
import com.aivle.bookapp.dto.BookPageResponse;
import com.aivle.bookapp.dto.BookResponse;
import com.aivle.bookapp.dto.BookUpdateRequest;
import com.aivle.bookapp.dto.BookVerifyRequest;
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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 도서 REST API (API 명세서 BOOK-01 ~ BOOK-05)
 * 요청은 DTO 로 받고, 응답은 BookResponse 로 변환해 반환한다 (passwordHash 미노출).
 */
@RestController
@RequestMapping("/books")
@RequiredArgsConstructor
public class BookController {

    // 도서 수정·삭제 인증 헤더 (헤더가 없으면 400 대신 403 이 나가도록 required = false 로 받음)
    private static final String BOOK_PASSWORD_HEADER = "X-Book-Password";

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

    /** AUTH-BOOK-01 도서 비밀번호 확인 — 200 {verified:true} / 400 / 403 불일치 / 404 */
    @PostMapping("/{id}/verify")
    public ResponseEntity<Map<String, Boolean>> verifyPassword(@PathVariable String id,
                                                               @Valid @RequestBody BookVerifyRequest request) {
        bookService.verifyPassword(id, request.getPassword());
        return ResponseEntity.ok(Map.of("verified", true));
    }

    /**
     * BOOK-04 도서 부분 수정 (AI 표지 저장 포함) — 200 OK / 400 / 403 / 404
     * X-Book-Password 헤더 필수 (누락·불일치 모두 403)
     */
    @PatchMapping("/{id}")
    public ResponseEntity<BookResponse> updateBook(@PathVariable String id,
                                                   @RequestHeader(value = BOOK_PASSWORD_HEADER, required = false) String password,
                                                   @Valid @RequestBody BookUpdateRequest request) {
        return ResponseEntity.ok(BookResponse.from(bookService.update(id, password, request)));
    }

    /** FAVORITE-01 즐겨찾기 전환 — 200 BookResponse / 404 (본문 없음, 비밀번호 불필요) */
    @PatchMapping("/{id}/favorite")
    public ResponseEntity<BookResponse> toggleFavorite(@PathVariable String id) {
        return ResponseEntity.ok(BookResponse.from(bookService.toggleFavorite(id)));
    }

    /** BOOK-05 도서 삭제 — 204 No Content / 403 / 404 (X-Book-Password 헤더 필수) */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable String id,
                                           @RequestHeader(value = BOOK_PASSWORD_HEADER, required = false) String password) {
        bookService.delete(id, password);
        return ResponseEntity.noContent().build();
    }

    // 도서 검색/필터 pageable
    @GetMapping("/search")
    public ResponseEntity<BookPageResponse> searchBooks(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "all") String filter,
            @RequestParam(required = false) String genre,
            @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(bookService.search(keyword, filter, genre, sort, page, size));
    }
}
