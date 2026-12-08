
package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.dto.BookCreateRequest;
import com.aivle.bookapp.dto.BookPageResponse;
import com.aivle.bookapp.dto.BookUpdateRequest;
import com.aivle.bookapp.repository.BookRepository;
import com.aivle.bookapp.repository.BookSpecifications;
import com.aivle.bookapp.exception.BadRequestException;
import com.aivle.bookapp.exception.BookNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookService {

    // 목록 정렬: 최신 등록순, 같으면 id 오름차순 (API 명세 BOOK-01)
    private static final Sort LIST_ORDER =
            Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"));

    private final BookRepository bookRepository;
    private final GenreClassifierService genreClassifierService;
    private final BookPasswordService bookPasswordService;

    // BOOK-01: 전체 도서 조회
    public List<Book> findAll() {
        return bookRepository.findAll(LIST_ORDER);
    }
    
    // 검색 정렬: latest(최근 등록순) / title(제목순), 같으면 id 오름차순으로 순서 고정
    private static final Sort SORT_TITLE =
            Sort.by(Sort.Order.asc("title"), Sort.Order.asc("id"));
    private static final List<String> FILTERS = List.of("all", "withCover", "withoutCover", "favorite");
    public static final int MAX_PAGE_SIZE = 50;

    // BOOK-02: 개별 도서 조회
    public Book findById(String id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    // BOOK-03: 도서 등록 (Controller 진입점)
    // 요청 DTO → Book 변환 + 비밀번호 bcrypt 해시 후, AI 분야 분류를 포함한 등록으로 위임
    @Transactional
    public Book create(BookCreateRequest request) {
        Book book = new Book();
        book.setTitle(request.getTitle().trim());
        book.setAuthor(request.getAuthor().trim());
        book.setContent(request.getContent());
        book.setGenre(blankToNull(request.getGenre()));
        book.setCoverImageUrl(blankToNull(request.getCoverImageUrl()));
        book.setIsFavorite(Boolean.TRUE.equals(request.getIsFavorite()));
        book.setPasswordHash(bookPasswordService.hash(request.getPassword()));

        return create(book, request.getGenreApiKey());
    }

    // BOOK-03: AI 분야 분류를 포함한 도서 등록
    @Transactional
    public Book create(Book book, String apiKey) {

        String genre = genreClassifierService.classify(book, apiKey);

        book.setGenre(genre);

        return bookRepository.save(book);
    }

    // AUTH-BOOK-01: 도서 비밀번호 확인 (불일치 403, 도서 없음 404)
    public void verifyPassword(String id, String password) {
        Book book = findById(id);
        bookPasswordService.verifyOrThrow(book, password);
    }

    // BOOK-04: 도서 부분 수정 (요청에 포함된 필드만 변경)
    // 순서: 도서 존재(404) → 비밀번호(403) → 변경
    @Transactional
    public Book update(String id, String password, BookUpdateRequest request) {
        Book book = findById(id);
        bookPasswordService.verifyOrThrow(book, password);

        if (request.has("title")) {
            book.setTitle(request.getTitle().trim());
        }

        if (request.has("author")) {
            book.setAuthor(request.getAuthor().trim());
        }

        if (request.has("content")) {
            book.setContent(request.getContent());
        }

        // genre / coverImageUrl 은 null 또는 "" 로 보내면 비움
        if (request.has("genre")) {
            book.setGenre(blankToNull(request.getGenre()));
        }

        if (request.has("coverImageUrl")) {
            book.setCoverImageUrl(blankToNull(request.getCoverImageUrl()));
        }

        return bookRepository.save(book);
    }

    // FAVORITE-01: 즐겨찾기 전환 (공개, 현재 상태 반전 + updatedAt 갱신)
    @Transactional
    public Book toggleFavorite(String id) {
        Book book = findById(id);
        book.setIsFavorite(!Boolean.TRUE.equals(book.getIsFavorite()));
        return bookRepository.save(book);
    }

    // BOOK-05: 도서 삭제 (도서 존재(404) → 비밀번호(403) → 삭제)
    @Transactional
    public void delete(String id, String password) {
        Book book = findById(id);
        bookPasswordService.verifyOrThrow(book, password);
        bookRepository.delete(book);
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    // BOOK-06: 도서 검색·필터·정렬·페이지 (GET /books/search)
    // 조건에 맞는 도서를 DB 에서 size 권만 꺼내고, 전체 개수·페이지 수를 함께 돌려준다
    public BookPageResponse search(String keyword, String filter, String genre,
                                   String sort, int page, int size) {
        if (!FILTERS.contains(filter)) {
            throw new BadRequestException("filter 는 all, withCover, withoutCover, favorite 중 하나여야 합니다.");
        }
        if (!"latest".equals(sort) && !"title".equals(sort)) {
            throw new BadRequestException("sort 는 latest 또는 title 이어야 합니다.");
        }
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException("page 는 0 이상, size 는 1~" + MAX_PAGE_SIZE + " 이어야 합니다.");
        }

        // 값이 있는 조건만 and 로 묶음 (BookSpecifications 는 조건이 없으면 null 반환)
        Specification<Book> spec = Stream.of(
                        BookSpecifications.keyword(keyword),
                        BookSpecifications.genre(genre),
                        BookSpecifications.listFilter(filter))
                .filter(Objects::nonNull)
                .reduce((root, query, cb) -> cb.conjunction(), Specification::and);

        Pageable pageable = PageRequest.of(page, size, "title".equals(sort) ? SORT_TITLE : LIST_ORDER);
        Page<Book> result = bookRepository.findAll(spec, pageable);

        // 필터 버튼 숫자는 검색 조건과 무관하게 전체 기준 (Repository 의 count 쿼리 메서드 사용)
        long all = bookRepository.count();
        long withCover = bookRepository.countByCoverImageUrlIsNotNull();
        BookPageResponse.Counts counts = new BookPageResponse.Counts(
                all, withCover, all - withCover, bookRepository.countByIsFavoriteTrue());

        return BookPageResponse.of(result, counts);
    }
}
