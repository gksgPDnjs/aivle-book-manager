package com.aivle.bookapp.controller;

import com.aivle.bookapp.domain.Book;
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
 *
 * 1일차: 엔드포인트 골격만 작성 (메서드 시그니처 + 응답 상태 코드).
 * 2일차 이후: BookService 주입 후 실제 로직 연결, @Valid 입력 검증 추가.
 */
@RestController
@RequestMapping("/books")
public class BookController {

    // TODO(2일차): BookService 구현 후 생성자 주입
    // private final BookService bookService;

    /** BOOK-01 전체 도서 조회 — 200 OK (없으면 빈 배열) */
    @GetMapping
    public ResponseEntity<List<Book>> getBooks() {
        // TODO: return ResponseEntity.ok(bookService.findAll());
        return notImplemented();
    }

    /** BOOK-02 도서 상세 조회 — 200 OK / 404 Not Found */
    @GetMapping("/{id}")
    public ResponseEntity<Book> getBook(@PathVariable String id) {
        // TODO: return ResponseEntity.ok(bookService.findById(id));
        return notImplemented();
    }

    /** BOOK-03 신규 도서 등록 — 201 Created / 400 Bad Request */
    @PostMapping
    public ResponseEntity<Book> createBook(@RequestBody Book request) {
        // TODO: @Valid 적용, return ResponseEntity.status(HttpStatus.CREATED).body(bookService.create(request));
        return notImplemented();
    }

    /** BOOK-04 도서 부분 수정 (AI 표지 저장 포함) — 200 OK / 400 / 404 */
    @PatchMapping("/{id}")
    public ResponseEntity<Book> updateBook(@PathVariable String id, @RequestBody Book request) {
        // TODO: return ResponseEntity.ok(bookService.update(id, request));
        return notImplemented();
    }

    /** BOOK-05 도서 삭제 — 204 No Content / 404 Not Found */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable String id) {
        // TODO: bookService.delete(id); return ResponseEntity.noContent().build();
        return notImplemented();
    }

    // 골격 단계 임시 응답 (로직 연결 시 제거)
    private static <T> ResponseEntity<T> notImplemented() {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }
}
