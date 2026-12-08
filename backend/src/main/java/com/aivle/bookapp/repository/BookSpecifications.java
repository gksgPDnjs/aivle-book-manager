package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.Book;
import org.springframework.data.jpa.domain.Specification;

/**
 * 도서 목록 검색 조건 (JPA Specification)
 *
 * 조건마다 작은 Specification 을 만들고, 값이 없으면 null 을 돌려줘서 "조건 없음"으로 처리한다.
 * BookService 에서 and 로 묶어 한 번의 쿼리(where ... and ... and ...)로 실행된다.
 */
public final class BookSpecifications {
    private BookSpecifications() {
    }
    
    // 제목 또는 저자에 키워드 포함 (대소문자 무시). LIKE 특수문자 %, _ 는 글자 그대로 검색
    public static Specification<Book> keyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        String pattern = "%" + escapeLike(keyword.trim().toLowerCase()) + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern, '\\'),
                cb.like(cb.lower(root.get("author")), pattern, '\\'));
    }

    // 분야 일치. "미분류" 는 분야가 비어 있는 도서 
    public static Specification<Book> genre(String genre) {
        if (genre == null || genre.isBlank()) {
            return null;
        }
        if ("미분류".equals(genre)) {
            return (root, query, cb) -> cb.isNull(root.get("genre"));
        }
        return (root, query, cb) -> cb.equal(root.get("genre"), genre);
    }

    // 목록 상단 필터: all(전체) / withCover(표지 있음) / withoutCover(표지 없음) / favorite(즐겨찾기) 
    public static Specification<Book> listFilter(String filter) {
        return switch (filter) {
            case "withCover" -> (root, query, cb) -> cb.isNotNull(root.get("coverImageUrl"));
            case "withoutCover" -> (root, query, cb) -> cb.isNull(root.get("coverImageUrl"));
            case "favorite" -> (root, query, cb) -> cb.isTrue(root.get("isFavorite"));
            default -> null; // all
        };
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
