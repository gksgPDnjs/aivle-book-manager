package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.domain.Comment;
import com.aivle.bookapp.dto.CommentCreateRequest;
import com.aivle.bookapp.exception.BookNotFoundException;
import com.aivle.bookapp.exception.CommentNotFoundException;
import com.aivle.bookapp.repository.BookRepository;
import com.aivle.bookapp.repository.CommentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommentService {

    // 댓글 목록 정렬: 작성 오래된 순, 같으면 id 오름차순 (COMMENT-01)
    private static final Sort LIST_ORDER =
            Sort.by(Sort.Order.asc("createdAt"), Sort.Order.asc("id"));

    private final BookRepository bookRepository;
    private final CommentRepository commentRepository;

    // COMMENT-01: 댓글 목록 (도서 없으면 404)
    public List<Comment> findAll(String bookId) {
        requireBook(bookId);
        return commentRepository.findByBook_Id(bookId, LIST_ORDER);
    }

    // COMMENT-02: 댓글 등록 (익명, 도서 updatedAt 은 바꾸지 않음)
    @Transactional
    public Comment create(String bookId, CommentCreateRequest request) {
        Book book = requireBook(bookId);

        Comment comment = new Comment();
        comment.setBook(book);
        comment.setAuthor(Comment.ANONYMOUS_AUTHOR);
        comment.setContent(request.getContent().trim());

        return commentRepository.save(comment);
    }

    // COMMENT-03: 댓글 삭제 (도서 없음·해당 도서의 댓글 아님 404)
    // 관리자 권한 확인은 Controller 앞단(관리자 인터셉터)에서 처리
    @Transactional
    public void delete(String bookId, String commentId) {
        requireBook(bookId);
        Comment comment = commentRepository.findByIdAndBook_Id(commentId, bookId)
                .orElseThrow(CommentNotFoundException::new);
        commentRepository.delete(comment);
    }

    private Book requireBook(String bookId) {
        return bookRepository.findById(bookId)
                .orElseThrow(() -> new BookNotFoundException(bookId));
    }
}
