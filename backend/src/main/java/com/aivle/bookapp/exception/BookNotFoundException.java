package com.aivle.bookapp.exception;

public class BookNotFoundException extends RuntimeException {
    public BookNotFoundException(Long id) {
        super("ID가 " + id + "인 도서를 찾을 수 없습니다.");
    }
}
