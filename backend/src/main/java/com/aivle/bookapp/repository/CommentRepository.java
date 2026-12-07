package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.Comment;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CommentRepository extends JpaRepository<Comment, String> {

    // 특정 도서의 댓글 목록
    List<Comment> findByBook_Id(String bookId, Sort sort);

    // 해당 도서에 속한 댓글만 조회 (다른 도서의 댓글 삭제 방지)
    Optional<Comment> findByIdAndBook_Id(String id, String bookId);
}
