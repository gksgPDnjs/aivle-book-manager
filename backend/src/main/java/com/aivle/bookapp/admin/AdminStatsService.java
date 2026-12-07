package com.aivle.bookapp.admin;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.exception.BadRequestException;
import com.aivle.bookapp.repository.BookRepository;
import com.aivle.bookapp.service.GenreClassifierService;

import lombok.RequiredArgsConstructor;

/**
 * 관리자 대시보드 통계 (4차 admin-stats.cjs 를 Java 로 옮김)
 * period: all | 7 | 30 (최근 기간은 한국 시간 기준 오늘 포함), category: 도서 분야 ("" 이면 전체)
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminStatsService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final String UNCATEGORIZED = "미분류";
    private static final String[] WEEKDAYS = {"일", "월", "화", "수", "목", "금", "토"};

    private final BookRepository bookRepository;

    public record Count(String label, long count) {
    }

    public record RecentBook(String id, String title, String author, String category, OffsetDateTime createdAt) {
    }

    public record Stats(long total, long withCover, long withoutCover, long favorites,
                        List<String> categories, List<Count> weekdays, long undated,
                        List<Count> byCategory, List<RecentBook> recentBooks) {
    }

    public Stats build(String period, String category) {
        return build(bookRepository.findAll(), period, category, Instant.now());
    }

    Stats build(List<Book> books, String period, String category, Instant now) {
        String p = period == null ? "all" : period;
        String c = category == null ? "" : category;
        if (!List.of("all", "7", "30").contains(p)) {
            throw new BadRequestException("통계 필터가 올바르지 않습니다.");
        }

        // 최근 7일 = 오늘(한국 시간) 0시 기준으로 6일 전 0시부터
        Instant start = p.equals("all") ? null
                : LocalDate.ofInstant(now, KST).minusDays(Long.parseLong(p) - 1).atStartOfDay(KST).toInstant();

        List<Book> filtered = books.stream()
                .filter(b -> c.isEmpty() || categoryOf(b).equals(c))
                .filter(b -> start == null || (b.getCreatedAt() != null
                        && !b.getCreatedAt().toInstant().isBefore(start)
                        && !b.getCreatedAt().toInstant().isAfter(now)))
                .toList();

        long[] weekdayCounts = new long[7];
        Map<String, Long> grouped = new LinkedHashMap<>();
        long withCover = 0;
        long favorites = 0;
        long undated = 0;
        for (Book book : filtered) {
            if (book.getCoverImageUrl() != null && !book.getCoverImageUrl().isBlank()) {
                withCover++;
            }
            if (Boolean.TRUE.equals(book.getIsFavorite())) {
                favorites++;
            }
            if (book.getCreatedAt() != null) {
                int dow = book.getCreatedAt().atZoneSameInstant(KST).getDayOfWeek().getValue() % 7; // 일=0
                weekdayCounts[dow]++;
            } else {
                undated++;
            }
            grouped.merge(categoryOf(book), 1L, Long::sum);
        }

        List<Count> weekdays = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            weekdays.add(new Count(WEEKDAYS[i], weekdayCounts[i]));
        }

        List<Count> byCategory = grouped.entrySet().stream()
                .map(e -> new Count(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(Count::count).reversed().thenComparing(Count::label))
                .toList();

        Set<String> categories = new LinkedHashSet<>(GenreClassifierService.GENRES);
        books.forEach(b -> categories.add(categoryOf(b)));
        categories.add(UNCATEGORIZED);

        List<RecentBook> recent = filtered.stream()
                .sorted(Comparator.comparing(Book::getCreatedAt,
                        Comparator.nullsLast(Comparator.<OffsetDateTime>reverseOrder())))
                .limit(10)
                .map(b -> new RecentBook(b.getId(), b.getTitle(), b.getAuthor(), categoryOf(b), b.getCreatedAt()))
                .toList();

        return new Stats(filtered.size(), withCover, filtered.size() - withCover, favorites,
                List.copyOf(categories), weekdays, undated, byCategory, recent);
    }

    private static String categoryOf(Book book) {
        return book.getGenre() == null || book.getGenre().isBlank() ? UNCATEGORIZED : book.getGenre().trim();
    }
}
