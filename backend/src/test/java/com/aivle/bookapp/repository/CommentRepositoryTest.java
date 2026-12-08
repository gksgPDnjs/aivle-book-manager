package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.domain.Comment;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:commentdb_test",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class CommentRepositoryTest {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;


    // 공통 테스트 도서 생성 및 저장
    private Book createTestBook(String title) {

        Book book = new Book();

        book.setTitle(title);
        book.setAuthor("테스트 저자");
        book.setContent("댓글 테스트용 도서 본문");
        book.setGenre("과학");

        return bookRepository.saveAndFlush(book);
    }


    // 공통 테스트 댓글 생성 및 저장
    private Comment createTestComment(
            Book book,
            String content
    ) {

        Comment comment = new Comment();

        comment.setBook(book);
        comment.setContent(content);

        return commentRepository.saveAndFlush(comment);
    }


    // 댓글 등록 및 기본값 검증
    @Test
    void commentCreateTest() {

        // given: 부모 도서 생성
        Book book = createTestBook("댓글 등록 테스트");

        String bookId = book.getId();

        // when: 댓글 등록
        Comment savedComment = createTestComment(
                book,
                "첫 번째 테스트 댓글입니다."
        );

        String commentId = savedComment.getId();

        entityManager.clear();

        // then: DB에서 댓글 재조회
        Comment foundComment = commentRepository
                .findById(commentId)
                .orElseThrow();

        // UUID 자동 생성 검증
        assertThat(foundComment.getId())
                .isNotNull()
                .hasSize(36);

        assertThat(UUID.fromString(foundComment.getId()))
                .isNotNull();

        // 댓글 내용 검증
        assertThat(foundComment.getContent())
                .isEqualTo("첫 번째 테스트 댓글입니다.");

        // 익명 작성자 기본값 검증
        assertThat(foundComment.getAuthor())
                .isEqualTo(Comment.ANONYMOUS_AUTHOR);

        // 댓글 작성일 자동 생성 검증
        assertThat(foundComment.getCreatedAt())
                .isNotNull();

        // 부모 도서 외래키 검증
        assertThat(foundComment.getBook().getId())
                .isEqualTo(bookId);

        // 부모 도서 정보 조회 검증
        assertThat(foundComment.getBook().getTitle())
                .isEqualTo("댓글 등록 테스트");
    }
    // 도서별 댓글 조회 및 작성순 정렬 검증
    @Test
    void commentSortTest() {

        // given: 서로 다른 도서 2개 생성
        Book bookA = createTestBook("도서 A");
        Book bookB = createTestBook("도서 B");

        String bookAId = bookA.getId();
        String bookBId = bookB.getId();

        OffsetDateTime oldDate =
                OffsetDateTime.parse("2026-12-01T09:00:00Z");

        OffsetDateTime newDate =
                OffsetDateTime.parse("2026-12-07T09:00:00Z");

        // 도서 A - 최근 댓글
        Comment comment1 = new Comment();
        comment1.setBook(bookA);
        comment1.setContent("도서 A 최근 댓글 1");
        comment1.setCreatedAt(newDate);
        commentRepository.saveAndFlush(comment1);

        // 도서 A - 오래된 댓글
        Comment comment2 = new Comment();
        comment2.setBook(bookA);
        comment2.setContent("도서 A 오래된 댓글");
        comment2.setCreatedAt(oldDate);
        commentRepository.saveAndFlush(comment2);

        // 도서 A - 작성 시간이 동일한 최근 댓글
        Comment comment3 = new Comment();
        comment3.setBook(bookA);
        comment3.setContent("도서 A 최근 댓글 2");
        comment3.setCreatedAt(newDate);
        commentRepository.saveAndFlush(comment3);

        // 도서 B - 별도 댓글
        Comment comment4 = createTestComment(
                bookB,
                "도서 B 댓글"
        );

        entityManager.clear();

        // when: 실제 Service와 동일한 정렬 조건
        Sort sort = Sort.by(
                Sort.Order.asc("createdAt"),
                Sort.Order.asc("id")
        );

        List<Comment> bookAComments =
                commentRepository.findByBook_Id(bookAId, sort);

        List<Comment> bookBComments =
                commentRepository.findByBook_Id(bookBId, sort);

        // then: 도서별 댓글 개수 검증
        assertThat(bookAComments).hasSize(3);
        assertThat(bookBComments).hasSize(1);

        // 다른 도서의 댓글이 포함되지 않는지 검증
        assertThat(bookAComments)
                .allMatch(comment ->
                        comment.getBook().getId().equals(bookAId));

        assertThat(bookBComments)
                .allMatch(comment ->
                        comment.getBook().getId().equals(bookBId));

        // 오래된 댓글이 가장 먼저 조회되는지 검증
        assertThat(bookAComments.get(0).getId())
                .isEqualTo(comment2.getId());

        // 작성 시간이 같으면 ID 오름차순 검증
        List<String> expectedSameTimeIds =
                List.of(comment1.getId(), comment3.getId())
                        .stream()
                        .sorted(Comparator.naturalOrder())
                        .toList();

        assertThat(bookAComments.subList(1, 3))
                .extracting(Comment::getId)
                .containsExactlyElementsOf(expectedSameTimeIds);

        // 도서 B 댓글 검증
        assertThat(bookBComments.get(0).getId())
                .isEqualTo(comment4.getId());
    }
    // 도서와 댓글 ID 일치 여부 검증
    @Test
    void commentOwnershipTest() {

        // given: 서로 다른 도서 2개 생성
        Book bookA = createTestBook("도서 A");
        Book bookB = createTestBook("도서 B");

        // 각 도서에 댓글 등록
        Comment commentA = createTestComment(
                bookA,
                "도서 A의 댓글"
        );

        Comment commentB = createTestComment(
                bookB,
                "도서 B의 댓글"
        );

        entityManager.clear();

        // 정상적인 도서와 댓글 조합
        assertThat(commentRepository.findByIdAndBook_Id(
                commentA.getId(),
                bookA.getId()
        )).isPresent();

        assertThat(commentRepository.findByIdAndBook_Id(
                commentB.getId(),
                bookB.getId()
        )).isPresent();

        // 다른 도서의 댓글 조회 방지
        assertThat(commentRepository.findByIdAndBook_Id(
                commentA.getId(),
                bookB.getId()
        )).isEmpty();

        assertThat(commentRepository.findByIdAndBook_Id(
                commentB.getId(),
                bookA.getId()
        )).isEmpty();

        // 존재하지 않는 댓글 ID 조회
        assertThat(commentRepository.findByIdAndBook_Id(
                UUID.randomUUID().toString(),
                bookA.getId()
        )).isEmpty();

        // 존재하지 않는 도서 ID 조회
        assertThat(commentRepository.findByIdAndBook_Id(
                commentA.getId(),
                UUID.randomUUID().toString()
        )).isEmpty();
    }
    // 개별 댓글 삭제 및 데이터 정합성 검증
    @Test
    void commentDeleteTest() {

        // given: 도서 2개 생성
        Book bookA = createTestBook("댓글 삭제 테스트 도서 A");
        Book bookB = createTestBook("댓글 삭제 테스트 도서 B");

        String bookAId = bookA.getId();
        String bookBId = bookB.getId();

        // 도서 A에 댓글 2개 등록
        Comment comment1 = createTestComment(
                bookA,
                "삭제할 댓글"
        );

        Comment comment2 = createTestComment(
                bookA,
                "유지할 댓글"
        );

        // 도서 B에 댓글 1개 등록
        Comment comment3 = createTestComment(
                bookB,
                "다른 도서의 댓글"
        );

        String comment1Id = comment1.getId();
        String comment2Id = comment2.getId();
        String comment3Id = comment3.getId();

        // when: 첫 번째 댓글만 삭제
        commentRepository.delete(comment1);
        commentRepository.flush();

        entityManager.clear();

        // then: 삭제 대상 댓글이 존재하지 않는지 검증
        assertThat(commentRepository.findById(comment1Id))
                .isEmpty();

        // 나머지 댓글은 유지되는지 검증
        assertThat(commentRepository.findById(comment2Id))
                .isPresent();

        assertThat(commentRepository.findById(comment3Id))
                .isPresent();

        // 부모 도서도 그대로 유지되는지 검증
        assertThat(bookRepository.findById(bookAId))
                .isPresent();

        assertThat(bookRepository.findById(bookBId))
                .isPresent();

        // 도서별 남은 댓글 개수 검증
        Sort sort = Sort.by(
                Sort.Order.asc("createdAt"),
                Sort.Order.asc("id")
        );

        assertThat(commentRepository.findByBook_Id(bookAId, sort))
                .hasSize(1)
                .extracting(Comment::getId)
                .containsExactly(comment2Id);

        assertThat(commentRepository.findByBook_Id(bookBId, sort))
                .hasSize(1)
                .extracting(Comment::getId)
                .containsExactly(comment3Id);
    }
    // 부모 도서 삭제 시 소속 댓글 자동 삭제 검증
    @Test
    void commentCascadeDeleteTest() {

        // given: 도서 2개 생성
        Book bookA = createTestBook("Cascade 삭제 대상 도서");
        Book bookB = createTestBook("Cascade 유지 대상 도서");

        String bookAId = bookA.getId();
        String bookBId = bookB.getId();

        // 도서 A에 댓글 2개 등록
        Comment comment1 = createTestComment(
                bookA,
                "자동 삭제 대상 댓글 1"
        );

        Comment comment2 = createTestComment(
                bookA,
                "자동 삭제 대상 댓글 2"
        );

        // 도서 B에 댓글 1개 등록
        Comment comment3 = createTestComment(
                bookB,
                "유지 대상 댓글"
        );

        String comment1Id = comment1.getId();
        String comment2Id = comment2.getId();
        String comment3Id = comment3.getId();

        // 삭제 전 데이터 존재 확인
        assertThat(commentRepository.findById(comment1Id))
                .isPresent();

        assertThat(commentRepository.findById(comment2Id))
                .isPresent();

        assertThat(commentRepository.findById(comment3Id))
                .isPresent();

        entityManager.clear();

        // when: 댓글을 직접 삭제하지 않고 부모 도서만 삭제
        bookRepository.deleteById(bookAId);
        bookRepository.flush();

        entityManager.clear();

        // then: 부모 도서 삭제 확인
        assertThat(bookRepository.findById(bookAId))
                .isEmpty();

        // 소속 댓글도 자동 삭제됐는지 확인
        assertThat(commentRepository.findById(comment1Id))
                .isEmpty();

        assertThat(commentRepository.findById(comment2Id))
                .isEmpty();

        // 삭제된 도서의 댓글 목록 확인
        assertThat(commentRepository.findByBook_Id(
                bookAId,
                Sort.by("createdAt")
        )).isEmpty();

        // 다른 도서와 댓글은 유지되는지 확인
        assertThat(bookRepository.findById(bookBId))
                .isPresent();

        assertThat(commentRepository.findById(comment3Id))
                .isPresent();

        assertThat(commentRepository.findByBook_Id(
                bookBId,
                Sort.by("createdAt")
        )).hasSize(1);
    }
    // 댓글 등록 및 삭제 시 부모 도서 수정일 유지 검증
    @Test
    void commentBookTimestampTest() {

        // given: 부모 도서 생성
        Book book = new Book();

        book.setTitle("부모 도서 수정일 유지 테스트");
        book.setAuthor("테스트 저자");
        book.setContent("부모 도서 데이터 정합성 검증");
        book.setGenre("과학");

        // 비교를 위한 고정 시간 설정
        OffsetDateTime fixedDate =
                OffsetDateTime.parse("2026-12-01T09:00:00Z");

        book.setCreatedAt(fixedDate);
        book.setUpdatedAt(fixedDate);

        Book savedBook = bookRepository.saveAndFlush(book);

        String bookId = savedBook.getId();

        entityManager.clear();

        Book originalBook = bookRepository
                .findById(bookId)
                .orElseThrow();

        OffsetDateTime originalCreatedAt =
                originalBook.getCreatedAt();

        OffsetDateTime originalUpdatedAt =
                originalBook.getUpdatedAt();

        // when: 댓글 등록
        Comment comment = createTestComment(
                originalBook,
                "도서 수정일 유지 테스트 댓글"
        );

        String commentId = comment.getId();

        entityManager.clear();

        Book bookAfterCommentCreate = bookRepository
                .findById(bookId)
                .orElseThrow();

        // then: 댓글 등록 후 도서 등록일 및 수정일 유지
        assertThat(bookAfterCommentCreate.getCreatedAt())
                .isEqualTo(originalCreatedAt);

        assertThat(bookAfterCommentCreate.getUpdatedAt())
                .isEqualTo(originalUpdatedAt);

        // when: 댓글 삭제
        commentRepository.deleteById(commentId);
        commentRepository.flush();

        entityManager.clear();

        Book bookAfterCommentDelete = bookRepository
                .findById(bookId)
                .orElseThrow();

        // then: 댓글 삭제 후에도 도서 등록일 및 수정일 유지
        assertThat(bookAfterCommentDelete.getCreatedAt())
                .isEqualTo(originalCreatedAt);

        assertThat(bookAfterCommentDelete.getUpdatedAt())
                .isEqualTo(originalUpdatedAt);

        // 부모 도서의 주요 데이터 유지 검증
        assertThat(bookAfterCommentDelete.getTitle())
                .isEqualTo("부모 도서 수정일 유지 테스트");

        assertThat(bookAfterCommentDelete.getAuthor())
                .isEqualTo("테스트 저자");

        assertThat(bookAfterCommentDelete.getContent())
                .isEqualTo("부모 도서 데이터 정합성 검증");

        assertThat(bookAfterCommentDelete.getGenre())
                .isEqualTo("과학");

        // 댓글 삭제 여부 확인
        assertThat(commentRepository.findById(commentId))
                .isEmpty();
    }
    // 댓글 최대 길이 500자 저장 검증
    @Test
    void commentMaxLengthTest() {

        // given
        Book book = createTestBook("댓글 최대 길이 테스트");

        String content = "가".repeat(500);

        // when
        Comment comment = createTestComment(book, content);

        String commentId = comment.getId();

        entityManager.clear();

        // then
        Comment foundComment = commentRepository
                .findById(commentId)
                .orElseThrow();

        assertThat(foundComment.getContent())
                .hasSize(500)
                .isEqualTo(content);
    }
    // 댓글 최대 길이 501자 저장 실패 검증
    @Test
    void commentLengthExceededTest() {

        // given
        Book book = createTestBook("댓글 길이 초과 테스트");

        Comment comment = new Comment();

        comment.setBook(book);
        comment.setContent("가".repeat(501));

        // when & then
        assertThatThrownBy(() ->
                commentRepository.saveAndFlush(comment)
        ).isInstanceOf(DataIntegrityViolationException.class);
    }
    // 댓글 내용이 null일 경우 저장 실패 검증
    @Test
    void commentNullContentTest() {

        // given
        Book book = createTestBook("댓글 필수값 테스트");

        Comment comment = new Comment();

        comment.setBook(book);
        comment.setContent(null);

        // when & then
        assertThatThrownBy(() ->
                commentRepository.saveAndFlush(comment)
        ).isInstanceOf(DataIntegrityViolationException.class);
    }
    // 부모 도서가 없는 댓글 저장 실패 검증
    @Test
    void commentNullBookTest() {

        // given
        Comment comment = new Comment();

        comment.setBook(null);
        comment.setContent("부모 도서가 없는 댓글");

        // when & then
        assertThatThrownBy(() ->
                commentRepository.saveAndFlush(comment)
        ).isInstanceOf(DataIntegrityViolationException.class);
    }
    // 존재하지 않는 도서에 댓글 등록 시 외래키 위반 검증
    @Test
    void commentForeignKeyTest() {

        // given
        String commentId = UUID.randomUUID().toString();
        String invalidBookId = UUID.randomUUID().toString();

        // 존재하지 않는 도서인지 확인
        assertThat(bookRepository.findById(invalidBookId))
                .isEmpty();

        // when & then: DB에 직접 잘못된 외래키로 INSERT
        assertThatThrownBy(() ->
                jdbcTemplate.update(
                        """
                        INSERT INTO comments
                            (id, book_id, author, content, created_at)
                        VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)
                        """,
                        commentId,
                        invalidBookId,
                        "익명 사용자",
                        "존재하지 않는 도서의 댓글"
                )
        ).isInstanceOf(DataIntegrityViolationException.class);
    }
}