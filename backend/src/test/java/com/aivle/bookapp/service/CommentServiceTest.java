package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.domain.Comment;
import com.aivle.bookapp.dto.CommentCreateRequest;
import com.aivle.bookapp.exception.BookNotFoundException;
import com.aivle.bookapp.exception.CommentNotFoundException;
import com.aivle.bookapp.repository.BookRepository;
import com.aivle.bookapp.repository.CommentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private CommentRepository commentRepository;

    @InjectMocks
    private CommentService commentService;

    // 1. 댓글 목록 조회
    @Test
    void findAllTest() {
        when(bookRepository.findById("book-id")).thenReturn(Optional.of(new Book()));
        when(commentRepository.findByBook_Id(eq("book-id"), any(Sort.class)))
                .thenReturn(List.of(new Comment()));

        assertEquals(1, commentService.findAll("book-id").size());
    }

    // 2. 없는 도서의 댓글 목록 → 404 예외
    @Test
    void findAllBookNotFoundTest() {
        when(bookRepository.findById("invalid-id")).thenReturn(Optional.empty());

        assertThrows(BookNotFoundException.class, () -> commentService.findAll("invalid-id"));
    }

    // 3. 댓글 등록: 내용 trim, 익명 작성자, 부모 도서 연결
    @Test
    void createTest() {
        Book book = new Book();
        CommentCreateRequest request = new CommentCreateRequest();
        request.setContent("  잘 읽었습니다.  ");

        when(bookRepository.findById("book-id")).thenReturn(Optional.of(book));
        when(commentRepository.save(any(Comment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Comment result = commentService.create("book-id", request);

        assertEquals("잘 읽었습니다.", result.getContent());
        assertEquals("익명 사용자", result.getAuthor());
        assertSame(book, result.getBook());
    }

    // 4. 없는 도서에 댓글 등록 → 404 예외, 저장 안 함
    @Test
    void createBookNotFoundTest() {
        CommentCreateRequest request = new CommentCreateRequest();
        request.setContent("내용");

        when(bookRepository.findById("invalid-id")).thenReturn(Optional.empty());

        assertThrows(BookNotFoundException.class,
                () -> commentService.create("invalid-id", request));
        verify(commentRepository, never()).save(any(Comment.class));
    }

    // 5. 댓글 삭제
    @Test
    void deleteTest() {
        Comment comment = new Comment();

        when(bookRepository.findById("book-id")).thenReturn(Optional.of(new Book()));
        when(commentRepository.findByIdAndBook_Id("comment-id", "book-id"))
                .thenReturn(Optional.of(comment));

        commentService.delete("book-id", "comment-id");

        verify(commentRepository).delete(comment);
    }

    // 6. 다른 도서의 댓글이거나 없는 댓글 삭제 → 404 예외
    @Test
    void deleteCommentNotFoundTest() {
        when(bookRepository.findById("book-id")).thenReturn(Optional.of(new Book()));
        when(commentRepository.findByIdAndBook_Id("other-comment", "book-id"))
                .thenReturn(Optional.empty());

        assertThrows(CommentNotFoundException.class,
                () -> commentService.delete("book-id", "other-comment"));
        verify(commentRepository, never()).delete(any(Comment.class));
    }
}
