package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface BookRepository extends JpaRepository<Book, String>, JpaSpecificationExecutor<Book> {

    // 제목 또는 저자 키워드 검색
    List<Book> findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(
            String title, String author
    );
    // 장르별 도서 조회
    List<Book> findByGenre(String genre);

    // 즐겨찾기 도서 조회
    List<Book> findByIsFavoriteTrue();

    // 표지가 있는 도서 조회
    List<Book> findByCoverImageUrlIsNotNull();

    // 표지가 없는 도서 조회
    List<Book> findByCoverImageUrlIsNull();

    // 장르별 도서 개수 조회
    long countByGenre(String genre);

    // 즐겨찾기 도서 개수 조회
    long countByIsFavoriteTrue();

    // 표지가 있는 도서 개수 조회
    long countByCoverImageUrlIsNotNull();

    // 표지가 없는 도서 개수 조회
    long countByCoverImageUrlIsNull();
}
