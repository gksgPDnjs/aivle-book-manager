
package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.dto.BookCreateRequest;
import com.aivle.bookapp.dto.BookUpdateRequest;
import com.aivle.bookapp.repository.BookRepository;
import com.aivle.bookapp.exception.BookNotFoundException;
import com.aivle.bookapp.exception.ForbiddenException;
import com.aivle.bookapp.exception.BadRequestException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private GenreClassifierService genreClassifierService;

    @Mock
    private BookPasswordService bookPasswordService;

    @InjectMocks
    private BookService bookService;

    // 1. 전체 도서 조회
    @Test
    void findAllTest() {
        Book book = new Book();

        when(bookRepository.findAll(any(Sort.class)))
                .thenReturn(List.of(book));

        List<Book> result = bookService.findAll();

        assertEquals(1, result.size());
        verify(bookRepository).findAll(any(Sort.class));
    }

    // 2. 빈 도서 목록 조회
    @Test
    void findAllEmptyTest() {
        when(bookRepository.findAll(any(Sort.class)))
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
        BookCreateRequest request = new BookCreateRequest();
        request.setTitle("  테스트 도서  ");
        request.setContent("테스트 내용");
        request.setAuthor("테스트 저자");
        request.setGenre("");
        request.setCoverImageUrl("");
        request.setPassword("password123");

        when(bookRepository.save(any(Book.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Book result = bookService.create(request);

        assertEquals("테스트 도서", result.getTitle());
        assertEquals("테스트 내용", result.getContent());
        assertEquals("테스트 저자", result.getAuthor());
        assertNull(result.getGenre());
        assertNull(result.getCoverImageUrl());
        assertFalse(result.getIsFavorite());

        verify(bookRepository).save(any(Book.class));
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

        BookUpdateRequest request = new BookUpdateRequest();
        request.setTitle("수정된 제목");

        when(bookRepository.findById("test-id"))
                .thenReturn(Optional.of(book));

        when(bookRepository.save(book)).thenReturn(book);

        Book result = bookService.update("test-id", "password123", request);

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

        BookUpdateRequest request = new BookUpdateRequest();
        request.setCoverImageUrl("https://example.com/cover.png");

        when(bookRepository.findById("test-id"))
                .thenReturn(Optional.of(book));

        when(bookRepository.save(book)).thenReturn(book);

        Book result = bookService.update("test-id", "password123", request);

        assertEquals("기존 제목", result.getTitle());
        assertEquals("기존 내용", result.getContent());
        assertEquals("기존 저자", result.getAuthor());
        assertEquals("https://example.com/cover.png",
                result.getCoverImageUrl());

        verify(bookRepository).save(book);
    }

    // 7-1. 저자·장르 수정 (PATCH 5필드)
    @Test
    void updateAuthorAndGenreTest() {
        Book book = new Book();
        book.setTitle("기존 제목");
        book.setContent("기존 내용");
        book.setAuthor("기존 저자");

        BookUpdateRequest request = new BookUpdateRequest();
        request.setAuthor("수정 저자");
        request.setGenre("소설/시");

        when(bookRepository.findById("test-id"))
                .thenReturn(Optional.of(book));
        when(bookRepository.save(book)).thenReturn(book);

        Book result = bookService.update("test-id", "password123", request);

        assertEquals("기존 제목", result.getTitle());
        assertEquals("수정 저자", result.getAuthor());
        assertEquals("소설/시", result.getGenre());
    }

    // 7-2. genre·coverImageUrl 명시적 null/빈 문자열 → 비움
    @Test
    void updateClearGenreAndCoverTest() {
        Book book = new Book();
        book.setTitle("기존 제목");
        book.setGenre("에세이");
        book.setCoverImageUrl("data:image/png;base64,AAA");

        BookUpdateRequest request = new BookUpdateRequest();
        request.setGenre(null);
        request.setCoverImageUrl("");

        when(bookRepository.findById("test-id"))
                .thenReturn(Optional.of(book));
        when(bookRepository.save(book)).thenReturn(book);

        Book result = bookService.update("test-id", "password123", request);

        assertEquals("기존 제목", result.getTitle());
        assertNull(result.getGenre());
        assertNull(result.getCoverImageUrl());
    }

    // 8. 도서 삭제
    @Test
    void deleteTest() {
        Book book = new Book();

        when(bookRepository.findById("test-id"))
                .thenReturn(Optional.of(book));

        bookService.delete("test-id", "password123");

        verify(bookRepository).delete(book);
    }

    // 9. 존재하지 않는 도서 삭제
    @Test
    void deleteBookNotFoundTest() {
        when(bookRepository.findById("invalid-id"))
                .thenReturn(Optional.empty());

        assertThrows(
                BookNotFoundException.class,
                () -> bookService.delete("invalid-id", "password123")
        );

        verify(bookRepository, never()).delete(any(Book.class));
    }

    // 9-1. 등록 시 비밀번호는 해시로 저장
    @Test
    void createStoresPasswordHashTest() {
        BookCreateRequest request = new BookCreateRequest();
        request.setTitle("테스트 도서");
        request.setContent("테스트 내용");
        request.setAuthor("테스트 저자");
        request.setPassword("password123");

        when(bookPasswordService.hash("password123")).thenReturn("hashed-value");
        when(bookRepository.save(any(Book.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Book result = bookService.create(request);

        assertEquals("hashed-value", result.getPasswordHash());
    }

    // 9-2. 비밀번호가 틀리면 수정하지 않음
    @Test
    void updateWrongPasswordTest() {
        Book book = new Book();
        book.setTitle("기존 제목");

        BookUpdateRequest request = new BookUpdateRequest();
        request.setTitle("수정된 제목");

        when(bookRepository.findById("test-id"))
                .thenReturn(Optional.of(book));
        doThrow(new ForbiddenException("비밀번호가 올바르지 않습니다."))
                .when(bookPasswordService).verifyOrThrow(book, "wrong");

        assertThrows(
                ForbiddenException.class,
                () -> bookService.update("test-id", "wrong", request)
        );

        assertEquals("기존 제목", book.getTitle());
        verify(bookRepository, never()).save(any(Book.class));
    }

    // 9-3. 비밀번호가 틀리면 삭제하지 않음
    @Test
    void deleteWrongPasswordTest() {
        Book book = new Book();

        when(bookRepository.findById("test-id"))
                .thenReturn(Optional.of(book));
        doThrow(new ForbiddenException("비밀번호가 올바르지 않습니다."))
                .when(bookPasswordService).verifyOrThrow(book, null);

        assertThrows(
                ForbiddenException.class,
                () -> bookService.delete("test-id", null)
        );

        verify(bookRepository, never()).delete(any(Book.class));
    }

    // 9-4. 즐겨찾기 전환 (false → true → false)
    @Test
    void toggleFavoriteTest() {
        Book book = new Book();
        book.setIsFavorite(false);

        when(bookRepository.findById("test-id"))
                .thenReturn(Optional.of(book));
        when(bookRepository.save(book)).thenReturn(book);

        assertTrue(bookService.toggleFavorite("test-id").getIsFavorite());
        assertFalse(bookService.toggleFavorite("test-id").getIsFavorite());
    }

    // 9-5. 없는 도서 즐겨찾기 → 404 예외
    @Test
    void toggleFavoriteNotFoundTest() {
        when(bookRepository.findById("invalid-id"))
                .thenReturn(Optional.empty());

        assertThrows(
                BookNotFoundException.class,
                () -> bookService.toggleFavorite("invalid-id")
        );

        verify(bookRepository, never()).save(any(Book.class));
    }

    // 10. AI 도서 분야 자동 분류
    @Test
    void createWithAiGenreTest() {
        Book book = new Book();
        book.setTitle("인공지능의 이해");
        book.setAuthor("테스트 저자");
        book.setContent("인공지능과 머신러닝에 관한 내용");

        String apiKey = "test-api-key";

        when(genreClassifierService.classify(book, apiKey))
                .thenReturn("과학");

        when(bookRepository.save(book))
                .thenReturn(book);

        Book result = bookService.create(book, apiKey);

        assertEquals("과학", result.getGenre());

        verify(genreClassifierService).classify(book, apiKey);
        verify(bookRepository).save(book);
    }

    // 11. 사용자가 지정한 분야 유지
    @Test
    void createWithManualGenreTest() {
        Book book = new Book();
        book.setTitle("경제학 입문");
        book.setAuthor("테스트 저자");
        book.setContent("경제학 기초 내용");
        book.setGenre("경제경영");

        when(genreClassifierService.classify(book, ""))
                .thenReturn("경제경영");

        when(bookRepository.save(book))
                .thenReturn(book);

        Book result = bookService.create(book, "");

        assertEquals("경제경영", result.getGenre());

        verify(genreClassifierService).classify(book, "");
        verify(bookRepository).save(book);
    }

    // 12. AI 분야 분류 실패 시 저장 방지
    @Test
    void createWithGenreFailureTest() {
        Book book = new Book();
        book.setTitle("테스트 도서");

        when(genreClassifierService.classify(book, ""))
                .thenThrow(new BadRequestException(
                        "API Key를 입력해 주세요."
                ));

        assertThrows(
                BadRequestException.class,
                () -> bookService.create(book, "")
        );

        verify(bookRepository, never()).save(any(Book.class));
    }
}
