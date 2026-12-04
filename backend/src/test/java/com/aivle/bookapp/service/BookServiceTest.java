package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.repository.BookRepository;
import com.aivle.bookapp.exception.BookNotFoundException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private BookService bookService;

    // 1. 전체 도서 조회
    @Test
    void findAllTest() {
        Book book = new Book();

        when(bookRepository.findAll())
                .thenReturn(List.of(book));

        List<Book> result = bookService.findAll();

        assertEquals(1, result.size());
        verify(bookRepository).findAll();
    }

    // 2. 빈 도서 목록 조회
    @Test
    void findAllEmptyTest() {
        when(bookRepository.findAll())
                .thenReturn(List.of());

        assertTrue(bookService.findAll().isEmpty());
    }

    // 3. 개별 도서 조회
    @Test
    void findByIdTest() {
        Book book = new Book();

        when(bookRepository.findById("test-id"))
                .thenReturn(Optional.of(book));

        Book result = bookService.findById("test-id");

        assertSame(book, result);
    }

    // 4. 존재하지 않는 도서 조회
    @Test
    void bookNotFoundTest() {
        when(bookRepository.findById("invalid-id"))
                .thenReturn(Optional.empty());

        assertThrows(
                BookNotFoundException.class,
                () -> bookService.findById("invalid-id")
        );
    }

    // 5. 도서 등록
    @Test
    void createTest() {
        Book book = new Book();
        book.setTitle("테스트 도서");
        book.setContent("테스트 내용");
        book.setAuthor("테스트 저자");

        when(bookRepository.save(book)).thenReturn(book);

        Book result = bookService.create(book);

        assertSame(book, result);
        assertEquals("테스트 도서", result.getTitle());
        assertEquals("테스트 내용", result.getContent());
        assertEquals("테스트 저자", result.getAuthor());

        verify(bookRepository).save(book);
    }

    // 6. 도서 부분 수정
    @Test
    void updateTest() {
        Book book = new Book();
        book.setId("test-id");
        book.setTitle("기존 제목");
        book.setContent("기존 내용");
        book.setAuthor("기존 저자");
        book.setCreatedAt(OffsetDateTime.now());

        var createdAt = book.getCreatedAt();

        Book request = new Book();
        request.setTitle("수정된 제목");

        when(bookRepository.findById("test-id"))
                .thenReturn(Optional.of(book));

        when(bookRepository.save(book)).thenReturn(book);

        Book result = bookService.update("test-id", request);

        assertEquals("수정된 제목", result.getTitle());
        assertEquals("기존 내용", result.getContent());
        assertEquals("기존 저자", result.getAuthor());
        assertEquals("test-id", result.getId());
        assertEquals(createdAt, result.getCreatedAt());

        verify(bookRepository).save(book);
    }

    // 7. AI 표지 이미지 수정
    @Test
    void updateCoverImageTest() {
        Book book = new Book();
        book.setTitle("기존 제목");
        book.setContent("기존 내용");
        book.setAuthor("기존 저자");

        Book request = new Book();
        request.setCoverImageUrl("https://example.com/cover.png");

        when(bookRepository.findById("test-id"))
                .thenReturn(Optional.of(book));

        when(bookRepository.save(book)).thenReturn(book);

        Book result = bookService.update("test-id", request);

        assertEquals("기존 제목", result.getTitle());
        assertEquals("기존 내용", result.getContent());
        assertEquals("기존 저자", result.getAuthor());
        assertEquals("https://example.com/cover.png",
                result.getCoverImageUrl());

        verify(bookRepository).save(book);
    }

    // 8. 도서 삭제
    @Test
    void deleteTest() {
        Book book = new Book();

        when(bookRepository.findById("test-id"))
                .thenReturn(Optional.of(book));

        bookService.delete("test-id");

        verify(bookRepository).delete(book);
    }

    // 9. 존재하지 않는 도서 삭제
    @Test
    void deleteBookNotFoundTest() {
        when(bookRepository.findById("invalid-id"))
                .thenReturn(Optional.empty());

        assertThrows(
                BookNotFoundException.class,
                () -> bookService.delete("invalid-id")
        );

        verify(bookRepository, never()).delete(any(Book.class));
    }
}