package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.exception.ForbiddenException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BookPasswordServiceTest {

    private static final String MASTER = "master-password-1234";

    private final BookPasswordService service = new BookPasswordService(MASTER);

    private Book bookWithPassword(String raw) {
        Book book = new Book();
        book.setPasswordHash(service.hash(raw));
        return book;
    }

    // 해시는 평문과 다르고, 같은 비밀번호로 확인 가능
    @Test
    void hashAndMatchTest() {
        Book book = bookWithPassword("password123");

        assertNotEquals("password123", book.getPasswordHash());
        assertTrue(service.matches(book, "password123"));
        assertFalse(service.matches(book, "password124"));
    }

    // 비밀번호 누락·빈 값은 불일치
    @Test
    void emptyPasswordTest() {
        Book book = bookWithPassword("password123");

        assertFalse(service.matches(book, null));
        assertFalse(service.matches(book, ""));
    }

    // 마스터 비밀번호는 어떤 도서에도 통과 (해시 없는 도서 포함)
    @Test
    void masterPasswordTest() {
        assertTrue(service.matches(bookWithPassword("password123"), MASTER));
        assertTrue(service.matches(new Book(), MASTER));
    }

    // 해시 없는 도서는 마스터 외에는 불일치
    @Test
    void nullHashTest() {
        assertFalse(service.matches(new Book(), "password123"));
    }

    // 마스터가 11자 미만이면 비활성화
    @Test
    void shortMasterDisabledTest() {
        BookPasswordService noMaster = new BookPasswordService("short");

        assertFalse(noMaster.matches(new Book(), "short"));
    }

    // 불일치 시 403 예외
    @Test
    void verifyOrThrowTest() {
        Book book = bookWithPassword("password123");

        assertDoesNotThrow(() -> service.verifyOrThrow(book, "password123"));
        assertThrows(ForbiddenException.class, () -> service.verifyOrThrow(book, "wrong-pass"));
    }
}
