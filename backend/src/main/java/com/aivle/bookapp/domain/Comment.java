package com.aivle.bookapp.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/**
 * 도서 댓글 (ERD COMMENTS)
 * 도서 1 : 댓글 0..N, 도서 삭제 시 DB FK(ON DELETE CASCADE)로 댓글도 함께 삭제
 */
@Entity
@Table(name = "comments")
@Getter
@Setter
@NoArgsConstructor
public class Comment {

    // 익명 댓글 작성자 표시명 (서버가 지정)
    public static final String ANONYMOUS_AUTHOR = "익명 사용자";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(length = 36)
    private String id;

    // 부모 도서 (필수)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_comments_book"))
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Book book;

    // 작성자 표시명
    @Column(nullable = false, length = 100)
    private String author;

    // 댓글 내용 (trim 후 1~500자)
    @Column(nullable = false, length = 500)
    private String content;

    // 작성일 (서버 UTC)
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now(ZoneOffset.UTC);
        }
        if (author == null) {
            author = ANONYMOUS_AUTHOR;
        }
    }
}
