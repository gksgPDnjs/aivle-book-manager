package com.aivle.bookapp.controller;

import com.aivle.bookapp.dto.CommentCreateRequest;
import com.aivle.bookapp.dto.CommentResponse;
import com.aivle.bookapp.exception.CommentNotFoundException;
import com.aivle.bookapp.service.CommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 도서 댓글 REST API (API 명세서 COMMENT-01 ~ 03)
 * 조회·등록은 공개(익명). 삭제(COMMENT-03)는 관리자 세션 필요 (AdminInterceptor).
 */
@RestController
@RequestMapping("/books/{bookId}/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    /** COMMENT-01 댓글 목록 — 200 (없으면 []) / 도서 없음 404 */
    @GetMapping
    public ResponseEntity<List<CommentResponse>> getComments(@PathVariable String bookId) {
        List<CommentResponse> comments = commentService.findAll(bookId).stream()
                .map(CommentResponse::from)
                .toList();
        return ResponseEntity.ok(comments);
    }

    /** COMMENT-02 댓글 등록 — 201 / 내용 오류 400 / 도서 없음 404 */
    @PostMapping
    public ResponseEntity<CommentResponse> createComment(@PathVariable String bookId,
                                                         @Valid @RequestBody CommentCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CommentResponse.from(commentService.create(bookId, request)));
    }

    /**
     * COMMENT-03 댓글 삭제 — 200 {message} / 세션 없음·만료 401 / X-Admin-Request 누락 403 / 도서·댓글 없음 404
     * 관리자 확인은 AdminInterceptor(WebConfig 의 /books/{id}/comments/{commentId} 경로)에서 처리
     */
    @DeleteMapping("/{commentId}")
    public ResponseEntity<Map<String, String>> deleteComment(@PathVariable String bookId,
                                                             @PathVariable String commentId) {
        commentService.delete(bookId, commentId);
        return ResponseEntity.ok(Map.of("message", "댓글이 삭제되었습니다."));
    }

    // 댓글 없음 404 (공통 핸들러 수정 없이 이 컨트롤러에서 처리)
    @ExceptionHandler(CommentNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleCommentNotFound(CommentNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("status", 404, "message", e.getMessage()));
    }
}
