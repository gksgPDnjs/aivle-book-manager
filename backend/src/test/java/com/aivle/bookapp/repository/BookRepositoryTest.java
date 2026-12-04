package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.Book;

import jakarta.persistence.EntityManager;
import jakarta.validation.Validator;
import jakarta.validation.ConstraintViolationException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:bookdb_test",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class BookRepositoryTest {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private Validator validator;

    // 1. 기본 CRUD 테스트
    @Test
    void bookCrudTest() {

        // 도서 등록
        Book book = new Book();
        book.setTitle("테스트 도서");
        book.setAuthor("테스트 저자");
        book.setContent("도서 CRUD 테스트 본문");
        book.setGenre("소설");

        Book savedBook = bookRepository.saveAndFlush(book);
        String bookId = savedBook.getId();

        // UUID 생성 확인
        assertNotNull(bookId);
        assertDoesNotThrow(() -> UUID.fromString(bookId));

        entityManager.clear();

        Book persistedBook = bookRepository.findById(bookId)
                .orElseThrow();

        // 등록일, 수정일, 즐겨찾기 확인
        assertNotNull(persistedBook.getCreatedAt());
        assertNotNull(persistedBook.getUpdatedAt());
        assertEquals(false, persistedBook.getIsFavorite());

        System.out.println("도서 등록 성공: " + bookId);

        // 전체 도서 조회
        assertTrue(bookRepository.findAll()
                .stream()
                .anyMatch(b -> bookId.equals(b.getId())));

        System.out.println("전체 도서 조회 성공");

        // 개별 도서 조회
        Book foundBook = bookRepository.findById(bookId)
                .orElseThrow();

        assertEquals("테스트 도서", foundBook.getTitle());
        assertEquals("테스트 저자", foundBook.getAuthor());

        System.out.println("개별 도서 조회 성공");

        OffsetDateTime originalCreatedAt =
                foundBook.getCreatedAt();

        OffsetDateTime originalUpdatedAt =
                foundBook.getUpdatedAt();

        // 도서 수정
        foundBook.setTitle("수정된 테스트 도서");

        bookRepository.saveAndFlush(foundBook);
        entityManager.clear();

        Book updatedBook = bookRepository.findById(bookId)
                .orElseThrow();

        assertEquals(
                "수정된 테스트 도서",
                updatedBook.getTitle()
        );

        // 기존 등록일 유지 확인
        assertEquals(
                originalCreatedAt.toInstant(),
                updatedBook.getCreatedAt().toInstant()
        );

        // 수정일 확인
        assertFalse(
                updatedBook.getUpdatedAt()
                        .isBefore(originalUpdatedAt)
        );

        System.out.println("도서 수정 성공");

        // 도서 삭제
        bookRepository.deleteById(bookId);
        bookRepository.flush();
        entityManager.clear();

        assertFalse(bookRepository.existsById(bookId));

        System.out.println("도서 삭제 성공");
    }

    // 2. 필수 입력값 검증
    @Test
    void bookRequiredValidationTest() {

        Book book = new Book();

        book.setTitle("   ");
        book.setAuthor("");
        book.setContent("");

        var violations = validator.validate(book);

        assertEquals(3, violations.size());

        violations.forEach(violation ->
                System.out.println(
                        violation.getPropertyPath()
                                + ": "
                                + violation.getMessage()
                )
        );
    }

    // 3. 최대 글자 수 검증
    @Test
    void bookLengthValidationTest() {

        Book book = new Book();

        book.setTitle("가".repeat(201));
        book.setAuthor("나".repeat(101));
        book.setContent("정상적인 본문");
        book.setGenre("다".repeat(51));

        var violations = validator.validate(book);

        assertEquals(3, violations.size());

        violations.forEach(violation ->
                System.out.println(
                        violation.getPropertyPath()
                                + ": "
                                + violation.getMessage()
                )
        );
    }

    // 4. 정상 데이터 검증
    @Test
    void bookValidDataTest() {

        Book book = new Book();

        book.setTitle("어린왕자");
        book.setAuthor("생텍쥐페리");
        book.setContent("정상적인 도서 본문");
        book.setGenre("소설");

        var violations = validator.validate(book);

        assertTrue(violations.isEmpty());

        System.out.println("정상 데이터 검증 성공");
    }

    // 5. 잘못된 데이터 저장 방지 검증
    @Test
    void bookInvalidSaveTest() {

        Book book = new Book();

        book.setTitle("   ");
        book.setAuthor("테스트 저자");
        book.setContent("테스트 본문");

        assertThrows(
                ConstraintViolationException.class,
                () -> bookRepository.saveAndFlush(book)
        );

        System.out.println("잘못된 데이터 저장 방지 성공");
    }
}