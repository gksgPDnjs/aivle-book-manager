package com.aivle.bookapp.dto;

import com.aivle.bookapp.domain.Book;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * 도서 응답 (BOOK-01~05, FAVORITE-01 공통)
 *
 * passwordHash 는 포함하지 않는다.
 * 날짜는 UTC ISO 8601, 소수초 6자리 + Z (예: 2026-12-04T05:00:00.123456Z)
 */
public record BookResponse(
        String id,
        String title,
        String author,
        String content,
        String coverImageUrl,
        String genre,
        Boolean isFavorite,
        String createdAt,
        String updatedAt
) {

    private static final DateTimeFormatter ISO_MICROS =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'");

    public static BookResponse from(Book book) {
        return new BookResponse(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getContent(),
                book.getCoverImageUrl(),
                book.getGenre(),
                Boolean.TRUE.equals(book.getIsFavorite()),
                format(book.getCreatedAt()),
                format(book.getUpdatedAt())
        );
    }

    private static String format(OffsetDateTime time) {
        return time == null ? null : time.withOffsetSameInstant(ZoneOffset.UTC).format(ISO_MICROS);
    }
}
