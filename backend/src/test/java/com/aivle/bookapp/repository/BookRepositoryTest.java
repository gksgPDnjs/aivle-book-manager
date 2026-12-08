package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.Book;

import jakarta.persistence.EntityManager;
import jakarta.validation.Validator;
import jakarta.validation.ConstraintViolationException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.Base64;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;
import static org.assertj.core.api.Assertions.assertThat;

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

    // 최신 등록순 및 동일 등록일 ID 오름차순 검증
    @Test
    void bookSortTest() {

        // given: 테스트 도서 3개 생성
        OffsetDateTime oldDate =
                OffsetDateTime.parse("2026-12-01T00:00:00Z");

        OffsetDateTime newDate =
                OffsetDateTime.parse("2026-12-07T00:00:00Z");

        Book oldBook = new Book();
        oldBook.setTitle("어린왕자");
        oldBook.setAuthor("생텍쥐페리");
        oldBook.setContent("정렬 테스트 도서 1");
        oldBook.setCreatedAt(oldDate);

        Book newBook1 = new Book();
        newBook1.setTitle("데미안");
        newBook1.setAuthor("헤르만 헤세");
        newBook1.setContent("정렬 테스트 도서 2");
        newBook1.setCreatedAt(newDate);

        Book newBook2 = new Book();
        newBook2.setTitle("악의 파라다이스");
        newBook2.setAuthor("기욤 뮈소");
        newBook2.setContent("정렬 테스트 도서 3");
        newBook2.setCreatedAt(newDate);

        bookRepository.saveAndFlush(oldBook);
        bookRepository.saveAndFlush(newBook1);
        bookRepository.saveAndFlush(newBook2);

        entityManager.clear();

        // when: 최신 BookService와 동일한 정렬 조건 적용
        Sort sort = Sort.by(
                Sort.Order.desc("createdAt"),
                Sort.Order.asc("id")
        );

        List<Book> books = bookRepository.findAll(sort);

        // then: 예상 정렬 순서 생성
        List<String> expectedIds = new ArrayList<>(
                List.of(newBook1.getId(), newBook2.getId())
        );

        expectedIds.sort(String::compareTo);
        expectedIds.add(oldBook.getId());

        // 실제 DB 조회 결과
        List<String> actualIds = books.stream()
                .map(Book::getId)
                .filter(expectedIds::contains)
                .toList();

        // 예상 순서와 실제 조회 순서 비교
        assertThat(actualIds)
                .containsExactlyElementsOf(expectedIds);
    }
    // 즐겨찾기 기본값 및 상태 변경 저장 검증
    @Test
    void bookFavoriteTest() {

        // given: 테스트 도서 생성
        Book book = new Book();
        book.setTitle("즐겨찾기 테스트");
        book.setAuthor("테스트 저자");
        book.setContent("즐겨찾기 상태 변경 검증");

        // 도서 저장
        Book savedBook = bookRepository.saveAndFlush(book);
        String bookId = savedBook.getId();

        entityManager.clear();

        // 최초 등록 시 즐겨찾기 기본값 검증
        Book foundBook = bookRepository.findById(bookId)
                .orElseThrow();

        assertThat(foundBook.getIsFavorite()).isFalse();

        // when: 즐겨찾기 등록
        foundBook.setIsFavorite(true);
        bookRepository.saveAndFlush(foundBook);

        entityManager.clear();

        // then: 즐겨찾기 등록 상태 확인
        Book favoriteBook = bookRepository.findById(bookId)
                .orElseThrow();

        assertThat(favoriteBook.getIsFavorite()).isTrue();

        // when: 즐겨찾기 해제
        favoriteBook.setIsFavorite(false);
        bookRepository.saveAndFlush(favoriteBook);

        entityManager.clear();

        // then: 즐겨찾기 해제 상태 확인
        Book resultBook = bookRepository.findById(bookId)
                .orElseThrow();

        assertThat(resultBook.getIsFavorite()).isFalse();
    }
    // 비밀번호 해시 저장 및 조회 검증
    @Test
    void bookPasswordHashTest() {

        // given: 테스트용 비밀번호 및 BCrypt 해시 생성
        String rawPassword = "testPassword123";

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder(12);

        String passwordHash = encoder.encode(rawPassword);

        // 테스트 도서 생성
        Book book = new Book();
        book.setTitle("비밀번호 테스트");
        book.setAuthor("테스트 저자");
        book.setContent("비밀번호 해시 저장 검증");
        book.setPasswordHash(passwordHash);

        // when: 도서 및 비밀번호 해시 저장
        Book savedBook = bookRepository.saveAndFlush(book);
        String bookId = savedBook.getId();

        // 영속성 컨텍스트 초기화
        entityManager.clear();

        // then: DB에서 도서 재조회
        Book foundBook = bookRepository.findById(bookId)
                .orElseThrow();

        // 비밀번호 해시가 정상적으로 저장되었는지 검증
        assertThat(foundBook.getPasswordHash())
                .isNotNull()
                .isEqualTo(passwordHash)
                .isNotEqualTo(rawPassword);

        // 저장된 해시가 원본 비밀번호와 일치하는지 검증
        assertThat(
                encoder.matches(
                        rawPassword,
                        foundBook.getPasswordHash()
                )
        ).isTrue();

        // 잘못된 비밀번호는 불일치하는지 검증
        assertThat(
                encoder.matches(
                        "wrongPassword",
                        foundBook.getPasswordHash()
                )
        ).isFalse();
    }
    // 장르 최초 저장, 변경 및 초기화 검증
    @Test
    void bookGenreUpdateTest() {

        // given: 테스트 도서 생성
        Book book = new Book();
        book.setTitle("장르 테스트");
        book.setAuthor("테스트 저자");
        book.setContent("도서 장르 저장 및 변경 검증");
        book.setGenre("소설/시");

        // 최초 도서 저장
        Book savedBook = bookRepository.saveAndFlush(book);
        String bookId = savedBook.getId();

        entityManager.clear();

        // 최초 장르 저장 확인
        Book foundBook = bookRepository.findById(bookId)
                .orElseThrow();

        assertThat(foundBook.getGenre())
                .isEqualTo("소설/시");

        // when: 장르 변경
        foundBook.setGenre("인문학");
        bookRepository.saveAndFlush(foundBook);

        entityManager.clear();

        // then: 변경된 장르 확인
        Book updatedBook = bookRepository.findById(bookId)
                .orElseThrow();

        assertThat(updatedBook.getGenre())
                .isEqualTo("인문학");

        // when: 장르 초기화
        updatedBook.setGenre(null);
        bookRepository.saveAndFlush(updatedBook);

        entityManager.clear();

        // then: 장르 초기화 확인
        Book resultBook = bookRepository.findById(bookId)
                .orElseThrow();

        assertThat(resultBook.getGenre()).isNull();

        // 다른 도서 정보가 유지되는지 확인
        assertThat(resultBook.getTitle())
                .isEqualTo("장르 테스트");

        assertThat(resultBook.getAuthor())
                .isEqualTo("테스트 저자");

        assertThat(resultBook.getContent())
                .isEqualTo("도서 장르 저장 및 변경 검증");
    }
    // 대용량 AI 표지 이미지 저장, 변경 및 초기화 검증
    @Test
    void bookCoverImageUpdateTest() {

        // given: 표지가 없는 테스트 도서 생성
        Book book = new Book();
        book.setTitle("AI 표지 테스트");
        book.setAuthor("테스트 저자");
        book.setContent("대용량 표지 이미지 저장 검증");

        Book savedBook = bookRepository.saveAndFlush(book);
        String bookId = savedBook.getId();

        entityManager.clear();

        // 최초 등록 시 표지가 없는지 확인
        Book foundBook = bookRepository.findById(bookId)
                .orElseThrow();

        assertThat(foundBook.getCoverImageUrl()).isNull();

        // 약 2MiB 크기의 테스트용 바이너리 데이터 생성
        byte[] imageBytes = new byte[2 * 1024 * 1024];
        Arrays.fill(imageBytes, (byte) 1);

        // Base64 Data URL 형식으로 변환
        String coverImageUrl = "data:image/png;base64,"
                + Base64.getEncoder().encodeToString(imageBytes);

        // when: AI 표지 이미지 저장
        foundBook.setCoverImageUrl(coverImageUrl);
        bookRepository.saveAndFlush(foundBook);

        entityManager.clear();

        // then: DB에서 표지 이미지 재조회
        Book updatedBook = bookRepository.findById(bookId)
                .orElseThrow();

        // 대용량 데이터가 손실 없이 저장되었는지 확인
        assertThat(updatedBook.getCoverImageUrl())
                .isNotNull()
                .isEqualTo(coverImageUrl);

        assertThat(updatedBook.getCoverImageUrl().length())
                .isEqualTo(coverImageUrl.length());

        // when: 새로운 표지 이미지 생성 및 변경
        Arrays.fill(imageBytes, (byte) 2);

        String newCoverImageUrl = "data:image/png;base64,"
                + Base64.getEncoder().encodeToString(imageBytes);

        updatedBook.setCoverImageUrl(newCoverImageUrl);
        bookRepository.saveAndFlush(updatedBook);

        entityManager.clear();

        // then: 변경된 표지 이미지 확인
        Book changedBook = bookRepository.findById(bookId)
                .orElseThrow();

        assertThat(changedBook.getCoverImageUrl())
                .isEqualTo(newCoverImageUrl)
                .isNotEqualTo(coverImageUrl);

        // when: 표지 이미지 초기화
        changedBook.setCoverImageUrl(null);
        bookRepository.saveAndFlush(changedBook);

        entityManager.clear();

        // then: 표지 초기화 및 기존 도서 정보 유지 확인
        Book resultBook = bookRepository.findById(bookId)
                .orElseThrow();

        assertThat(resultBook.getCoverImageUrl()).isNull();

        assertThat(resultBook.getTitle())
                .isEqualTo("AI 표지 테스트");

        assertThat(resultBook.getAuthor())
                .isEqualTo("테스트 저자");

        assertThat(resultBook.getContent())
                .isEqualTo("대용량 표지 이미지 저장 검증");
    }
    private Book createTestBook(
            String title,
            String author,
            String genre,
            boolean isFavorite,
            String coverImageUrl
    ) {
        Book book = new Book();

        book.setTitle(title);
        book.setAuthor(author);
        book.setContent("Repository 테스트용 도서 본문");
        book.setGenre(genre);
        book.setIsFavorite(isFavorite);
        book.setCoverImageUrl(coverImageUrl);

        return bookRepository.saveAndFlush(book);
    }
    // 제목 또는 저자 키워드 검색 검증
/*    @Test
    void bookSearchTest() {

        Book book1 = createTestBook(
                "Java Programming", "김개발",
                "과학", false, null
        );

        Book book2 = createTestBook(
                "데이터베이스 입문", "Java Expert",
                "과학", false, null
        );

        Book book3 = createTestBook(
                "디자인 입문", "이디자인",
                "예술", false, null
        );

        entityManager.clear();

        List<Book> result = bookRepository
                .findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(
                        "java", "java"
                );

        assertThat(result)
                .extracting(Book::getId)
                .contains(book1.getId(), book2.getId())
                .doesNotContain(book3.getId());
    }
    // 장르별 도서 조회 검증
    @Test
    void bookGenreFilterTest() {

        Book book1 = createTestBook(
                "과학 도서 1", "저자 1",
                "과학", false, null
        );

        Book book2 = createTestBook(
                "과학 도서 2", "저자 2",
                "과학", false, null
        );

        Book book3 = createTestBook(
                "예술 도서", "저자 3",
                "예술", false, null
        );

        entityManager.clear();

        List<Book> result = bookRepository.findByGenre("과학");

        assertThat(result)
                .extracting(Book::getId)
                .contains(book1.getId(), book2.getId())
                .doesNotContain(book3.getId());

        assertThat(result)
                .allMatch(book -> "과학".equals(book.getGenre()));
    }
    // 즐겨찾기 도서 필터링 검증
    @Test
    void bookFavoriteFilterTest() {

        Book book1 = createTestBook(
                "즐겨찾기 도서 1", "저자 1",
                "과학", true, null
        );

        Book book2 = createTestBook(
                "즐겨찾기 도서 2", "저자 2",
                "인문학", true, null
        );

        Book book3 = createTestBook(
                "일반 도서", "저자 3",
                "예술", false, null
        );

        entityManager.clear();

        List<Book> result =
                bookRepository.findByIsFavoriteTrue();

        assertThat(result)
                .extracting(Book::getId)
                .contains(book1.getId(), book2.getId())
                .doesNotContain(book3.getId());

        assertThat(result)
                .allMatch(book ->
                        Boolean.TRUE.equals(book.getIsFavorite()));
    }
    // 표지 이미지 유무에 따른 도서 조회 검증
    @Test
    void bookCoverFilterTest() {

        Book book1 = createTestBook(
                "표지가 있는 도서", "저자 1",
                "과학", false,
                "data:image/png;base64,AQID"
        );

        Book book2 = createTestBook(
                "표지가 없는 도서", "저자 2",
                "인문학", false, null
        );

        entityManager.clear();

        // 표지가 있는 도서 조회
        List<Book> withCover =
                bookRepository.findByCoverImageUrlIsNotNull();

        assertThat(withCover)
                .extracting(Book::getId)
                .contains(book1.getId())
                .doesNotContain(book2.getId());

        assertThat(withCover)
                .allMatch(book -> book.getCoverImageUrl() != null);

        // 표지가 없는 도서 조회
        List<Book> withoutCover =
                bookRepository.findByCoverImageUrlIsNull();

        assertThat(withoutCover)
                .extracting(Book::getId)
                .contains(book2.getId())
                .doesNotContain(book1.getId());

        assertThat(withoutCover)
                .allMatch(book -> book.getCoverImageUrl() == null);
    }*/
    // 도서 통계 집계 검증
    @Test
    void bookStatisticsTest() {

        // 테스트 전 기존 데이터 개수 확인
        long totalBefore = bookRepository.count();

        long scienceBefore =
                bookRepository.countByGenre("과학");

        long humanitiesBefore =
                bookRepository.countByGenre("인문학");

        long favoriteBefore =
                bookRepository.countByIsFavoriteTrue();

        long withCoverBefore =
                bookRepository.countByCoverImageUrlIsNotNull();

        long withoutCoverBefore =
                bookRepository.countByCoverImageUrlIsNull();

        // 테스트 도서 4개 저장
        createTestBook(
                "통계 도서 1", "저자 1",
                "과학", true,
                "data:image/png;base64,AQID"
        );

        createTestBook(
                "통계 도서 2", "저자 2",
                "과학", true, null
        );

        createTestBook(
                "통계 도서 3", "저자 3",
                "인문학", false,
                "data:image/png;base64,AQID"
        );

        createTestBook(
                "통계 도서 4", "저자 4",
                "예술", false, null
        );

        entityManager.clear();

        // 전체 도서 개수 검증
        assertThat(bookRepository.count())
                .isEqualTo(totalBefore + 4);

        // 장르별 도서 개수 검증
        assertThat(bookRepository.countByGenre("과학"))
                .isEqualTo(scienceBefore + 2);

        assertThat(bookRepository.countByGenre("인문학"))
                .isEqualTo(humanitiesBefore + 1);

        // 즐겨찾기 도서 개수 검증
        assertThat(bookRepository.countByIsFavoriteTrue())
                .isEqualTo(favoriteBefore + 2);

        // 표지가 있는 도서 개수 검증
        assertThat(bookRepository.countByCoverImageUrlIsNotNull())
                .isEqualTo(withCoverBefore + 2);

        // 표지가 없는 도서 개수 검증
        assertThat(bookRepository.countByCoverImageUrlIsNull())
                .isEqualTo(withoutCoverBefore + 2);
    }
}