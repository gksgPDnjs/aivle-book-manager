
package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.Book;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:specdb_test",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class BookSpecificationsTest {

    @Autowired
    private BookRepository bookRepository;

    private Book bookA;
    private Book bookB;
    private Book bookC;
    private Book bookD;
    private Book bookE;

    private static final Sort LATEST_ORDER = Sort.by(
            Sort.Order.desc("createdAt"),
            Sort.Order.asc("id")
    );

    private static final Sort TITLE_ORDER = Sort.by(
            Sort.Order.asc("title"),
            Sort.Order.asc("id")
    );

    // 테스트 도서 생성
    private Book createBook(
            String title,
            String author,
            String genre,
            boolean favorite,
            String coverImageUrl,
            OffsetDateTime createdAt
    ) {
        Book book = new Book();

        book.setTitle(title);
        book.setAuthor(author);
        book.setContent("검색 기능 테스트용 도서입니다.");
        book.setGenre(genre);
        book.setIsFavorite(favorite);
        book.setCoverImageUrl(coverImageUrl);
        book.setCreatedAt(createdAt);
        book.setUpdatedAt(createdAt);

        return bookRepository.saveAndFlush(book);
    }

    // 모든 테스트에서 동일한 조건의 데이터 사용
    @BeforeEach
    void setUp() {
        bookRepository.deleteAll();
        bookRepository.flush();

        OffsetDateTime baseTime =
                OffsetDateTime.parse("2026-12-08T00:00:00Z");

        bookA = createBook(
                "Java Basics", "Kim", "과학",
                true, "cover-a",
                baseTime
        );

        bookB = createBook(
                "Python Basics", "Java Lee", "과학",
                false, null,
                baseTime.minusDays(1)
        );

        bookC = createBook(
                "100%_Guide", "Park", null,
                true, null,
                baseTime.minusDays(2)
        );

        bookD = createBook(
                "100XXGuide", "Choi", "인문학",
                false, "cover-d",
                baseTime.minusDays(3)
        );

        bookE = createBook(
                "Java Advanced", "Han", "과학",
                true, null,
                baseTime
        );
    }

    // 도서 목록에서 ID 추출
    private List<String> ids(List<Book> books) {
        return books.stream()
                .map(Book::getId)
                .toList();
    }

    // 1. 제목 또는 저자 키워드 검색
    @Test
    @DisplayName("제목 또는 저자 키워드 검색")
    void keywordSearchTest() {

        List<Book> result = bookRepository.findAll(
                BookSpecifications.keyword("Java")
        );

        assertEquals(3, result.size());

        assertTrue(ids(result).containsAll(
                List.of(
                        bookA.getId(),
                        bookB.getId(),
                        bookE.getId()
                )
        ));

        assertFalse(ids(result).contains(bookC.getId()));
        assertFalse(ids(result).contains(bookD.getId()));
    }

    // 2. 대소문자 무시 및 검색어 공백 제거
    @Test
    @DisplayName("검색어 대소문자 무시 및 앞뒤 공백 제거")
    void keywordIgnoreCaseTest() {

        List<Book> result = bookRepository.findAll(
                BookSpecifications.keyword("  jAvA  ")
        );

        assertEquals(3, result.size());

        assertTrue(ids(result).containsAll(
                List.of(
                        bookA.getId(),
                        bookB.getId(),
                        bookE.getId()
                )
        ));
    }

    // 3. LIKE 특수문자 검색
    @Test
    @DisplayName("LIKE 특수문자를 일반 문자로 검색")
    void keywordSpecialCharacterTest() {

        List<Book> percentResult = bookRepository.findAll(
                BookSpecifications.keyword("%")
        );

        List<Book> underscoreResult = bookRepository.findAll(
                BookSpecifications.keyword("_")
        );

        assertEquals(
                List.of(bookC.getId()),
                ids(percentResult)
        );

        assertEquals(
                List.of(bookC.getId()),
                ids(underscoreResult)
        );
    }

    // 4. 분야별 및 미분류 필터링
    @Test
    @DisplayName("분야별 도서 및 미분류 도서 조회")
    void genreFilterTest() {

        List<Book> science = bookRepository.findAll(
                BookSpecifications.genre("과학")
        );

        List<Book> humanities = bookRepository.findAll(
                BookSpecifications.genre("인문학")
        );

        List<Book> uncategorized = bookRepository.findAll(
                BookSpecifications.genre("미분류")
        );

        assertEquals(3, science.size());

        assertTrue(ids(science).containsAll(
                List.of(
                        bookA.getId(),
                        bookB.getId(),
                        bookE.getId()
                )
        ));

        assertEquals(
                List.of(bookD.getId()),
                ids(humanities)
        );

        assertEquals(
                List.of(bookC.getId()),
                ids(uncategorized)
        );
    }

    // 5. 표지 유무 필터링
    @Test
    @DisplayName("표지 있는 도서 및 표지 없는 도서 조회")
    void coverFilterTest() {

        List<Book> withCover = bookRepository.findAll(
                BookSpecifications.listFilter("withCover")
        );

        List<Book> withoutCover = bookRepository.findAll(
                BookSpecifications.listFilter("withoutCover")
        );

        assertEquals(2, withCover.size());
        assertEquals(3, withoutCover.size());

        assertTrue(ids(withCover).containsAll(
                List.of(bookA.getId(), bookD.getId())
        ));

        assertTrue(ids(withoutCover).containsAll(
                List.of(
                        bookB.getId(),
                        bookC.getId(),
                        bookE.getId()
                )
        ));

        assertTrue(withCover.stream().allMatch(
                book -> book.getCoverImageUrl() != null
        ));

        assertTrue(withoutCover.stream().allMatch(
                book -> book.getCoverImageUrl() == null
        ));
    }

    // 6. 즐겨찾기 필터링
    @Test
    @DisplayName("즐겨찾기 도서만 조회")
    void favoriteFilterTest() {

        List<Book> result = bookRepository.findAll(
                BookSpecifications.listFilter("favorite")
        );

        assertEquals(3, result.size());

        assertTrue(ids(result).containsAll(
                List.of(
                        bookA.getId(),
                        bookC.getId(),
                        bookE.getId()
                )
        ));

        assertTrue(result.stream().allMatch(
                book -> Boolean.TRUE.equals(book.getIsFavorite())
        ));
    }

    // 7. 복합 조건 검색
    @Test
    @DisplayName("키워드, 분야, 즐겨찾기 복합 검색")
    void combinedFilterTest() {

        Specification<Book> spec =
                BookSpecifications.keyword("Java")
                        .and(BookSpecifications.genre("과학"))
                        .and(BookSpecifications.listFilter("favorite"));

        List<Book> result = bookRepository.findAll(spec);

        assertEquals(2, result.size());

        assertTrue(ids(result).containsAll(
                List.of(bookA.getId(), bookE.getId())
        ));

        assertFalse(ids(result).contains(bookB.getId()));
    }

    // 8. 최신 등록순, 제목순 및 ID 정렬
    @Test
    @DisplayName("최신 등록순 및 제목순 정렬")
    void sortTest() {

        List<Book> latest = bookRepository.findAll(
                LATEST_ORDER
        );

        List<String> sameDateIds = Stream.of(
                bookA.getId(),
                bookE.getId()
        ).sorted().toList();

        List<String> expectedLatest = Stream.concat(
                sameDateIds.stream(),
                Stream.of(
                        bookB.getId(),
                        bookC.getId(),
                        bookD.getId()
                )
        ).toList();

        assertEquals(expectedLatest, ids(latest));

        List<Book> titleOrder = bookRepository.findAll(
                TITLE_ORDER
        );

        assertEquals(
                List.of(
                        bookC.getId(),
                        bookD.getId(),
                        bookE.getId(),
                        bookA.getId(),
                        bookB.getId()
                ),
                ids(titleOrder)
        );
    }

    // 9. 페이지네이션 및 빈 검색 결과
    @Test
    @DisplayName("페이지 크기, 전체 개수 및 빈 페이지 검증")
    void paginationTest() {

        Specification<Book> allSpec =
                (root, query, cb) -> cb.conjunction();

        Page<Book> firstPage = bookRepository.findAll(
                allSpec,
                PageRequest.of(0, 2, TITLE_ORDER)
        );

        Page<Book> secondPage = bookRepository.findAll(
                allSpec,
                PageRequest.of(1, 2, TITLE_ORDER)
        );

        Page<Book> thirdPage = bookRepository.findAll(
                allSpec,
                PageRequest.of(2, 2, TITLE_ORDER)
        );

        assertEquals(5L, firstPage.getTotalElements());
        assertEquals(3, firstPage.getTotalPages());
        assertEquals(0, firstPage.getNumber());
        assertEquals(2, firstPage.getSize());

        assertEquals(
                List.of(bookC.getId(), bookD.getId()),
                ids(firstPage.getContent())
        );

        assertEquals(
                List.of(bookE.getId(), bookA.getId()),
                ids(secondPage.getContent())
        );

        assertEquals(
                List.of(bookB.getId()),
                ids(thirdPage.getContent())
        );

        // 범위를 벗어난 페이지
        Page<Book> emptyPage = bookRepository.findAll(
                allSpec,
                PageRequest.of(3, 2, TITLE_ORDER)
        );

        assertTrue(emptyPage.isEmpty());
        assertEquals(5L, emptyPage.getTotalElements());

        // 검색 결과가 없는 경우
        Page<Book> noResult = bookRepository.findAll(
                BookSpecifications.keyword("존재하지않는도서"),
                PageRequest.of(0, 2, TITLE_ORDER)
        );

        assertTrue(noResult.isEmpty());
        assertEquals(0L, noResult.getTotalElements());
    }

    // 10. 검색 조건과 무관한 전체 집계
    @Test
    @DisplayName("전체 도서 및 표지 유무, 즐겨찾기 집계")
    void globalCountsTest() {

        long all = bookRepository.count();

        long withCover =
                bookRepository.countByCoverImageUrlIsNotNull();

        long withoutCover = all - withCover;

        long favorite =
                bookRepository.countByIsFavoriteTrue();

        assertEquals(5L, all);
        assertEquals(2L, withCover);
        assertEquals(3L, withoutCover);
        assertEquals(3L, favorite);

        Page<Book> filtered = bookRepository.findAll(
                BookSpecifications.genre("과학"),
                PageRequest.of(0, 2, LATEST_ORDER)
        );

        assertEquals(3L, filtered.getTotalElements());
        assertEquals(2, filtered.getContent().size());

        // 검색 이후에도 전체 도서 집계는 동일
        assertEquals(5L, bookRepository.count());
        assertEquals(
                2L,
                bookRepository.countByCoverImageUrlIsNotNull()
        );
        assertEquals(
                3L,
                bookRepository.countByIsFavoriteTrue()
        );
    }
}
