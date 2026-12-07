package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// 외부 API 를 호출하지 않는 경로만 검증
class GenreClassifierServiceTest {

    private final GenreClassifierService service = new GenreClassifierService();

    private Book book(String genre) {
        Book book = new Book();
        book.setTitle("테스트 도서");
        book.setAuthor("테스트 저자");
        book.setContent("테스트 내용");
        book.setGenre(genre);
        return book;
    }

    // 허용 분야면 Key 없이 그대로 사용
    @Test
    void allowedGenreWithoutKeyTest() {
        assertEquals("에세이", service.classify(book(" 에세이 "), null));
    }

    // 분류가 필요한데 Key 가 없으면 400 예외
    @Test
    void missingKeyTest() {
        assertThrows(BadRequestException.class, () -> service.classify(book(null), null));
        assertThrows(BadRequestException.class, () -> service.classify(book("없는분야"), "  "));
    }
}
