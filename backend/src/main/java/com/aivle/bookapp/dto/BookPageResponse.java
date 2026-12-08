package com.aivle.bookapp.dto;

import com.aivle.bookapp.domain.Book;
import org.springframework.data.domain.Page;

import java.util.List;


// 도서 검색·페이지 응답 (GET /books/search)

public record BookPageResponse(
        List<BookResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        Counts counts
) {

    /** 검색 조건과 무관한 전체 도서 기준 개수 (전체 / 표지 있음 / 표지 없음 / 즐겨찾기) */
    public record Counts(long all, long withCover, long withoutCover, long favorite) {
    }

    public static BookPageResponse of(Page<Book> page, Counts counts) {
        return new BookPageResponse(
                page.getContent().stream().map(BookResponse::from).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                Math.max(1, page.getTotalPages()),
                counts);
    }
}
