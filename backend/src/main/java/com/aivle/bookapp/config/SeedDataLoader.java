package com.aivle.bookapp.config;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.domain.Comment;
import com.aivle.bookapp.repository.BookRepository;
import com.aivle.bookapp.repository.CommentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Optional;


// 서버 시작 시 4차 json-server 데이터(frontend/db.json)를 H2 에 불러온다.
@Slf4j
@Component
@RequiredArgsConstructor
public class SeedDataLoader implements ApplicationRunner {

    private final BookRepository bookRepository;
    private final CommentRepository commentRepository;
    private final ObjectMapper objectMapper;

    @Value("${app.seed.json-path:}")
    private String jsonPaths;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (jsonPaths == null || jsonPaths.isBlank()) {
            return;
        }
        if (bookRepository.count() > 0) {
            log.info("[seed] 이미 도서가 있어 db.json 불러오기를 건너뜁니다.");
            return;
        }
        Optional<Path> found = Arrays.stream(jsonPaths.split(","))
                .map(String::trim)
                .filter(p -> !p.isEmpty())
                .map(Path::of)
                .filter(Files::isRegularFile)
                .findFirst();
        if (found.isEmpty()) {
            log.info("[seed] db.json 파일을 찾지 못해 빈 DB 로 시작합니다. (경로: {})", jsonPaths);
            return;
        }

        Path path = found.get();
        JsonNode root;
        try {
            root = objectMapper.readTree(path.toFile());
        } catch (RuntimeException e) {
            log.warn("[seed] {} 을(를) 읽지 못했습니다: {}", path, e.getMessage());
            return;
        }

        int books = 0;
        int comments = 0;
        int skipped = 0;
        for (JsonNode node : root.path("books")) {
            String title = text(node, "title");
            String author = text(node, "author");
            String content = text(node, "content");
            // 필수값이 없거나 길이 제한을 넘는 도서는 건너뜀
            if (title == null || author == null || content == null
                    || title.length() > 200 || author.length() > 100) {
                skipped++;
                continue;
            }

            Book book = new Book();
            book.setTitle(title);
            book.setAuthor(author);
            book.setContent(content);
            book.setCoverImageUrl(text(node, "coverImageUrl"));
            String genre = text(node, "genre");
            book.setGenre(genre != null && genre.length() <= 50 ? genre : null);
            book.setIsFavorite(node.path("isFavorite").asBoolean(false));
            String hash = text(node, "passwordHash");
            book.setPasswordHash(hash != null && hash.startsWith("$2") ? hash : null);
            book.setCreatedAt(time(node, "createdAt"));
            book.setUpdatedAt(time(node, "updatedAt"));
            Book saved = bookRepository.save(book);
            books++;

            // 도서 안에 들어 있는 댓글 (있을 때만)
            for (JsonNode c : node.path("comments")) {
                String text = text(c, "content");
                if (text == null || text.length() > 500) {
                    continue;
                }
                Comment comment = new Comment();
                comment.setBook(saved);
                comment.setAuthor(Optional.ofNullable(text(c, "author")).orElse(Comment.ANONYMOUS_AUTHOR));
                comment.setContent(text);
                comment.setCreatedAt(time(c, "createdAt"));
                commentRepository.save(comment);
                comments++;
            }
        }
        log.info("[seed] {} 에서 도서 {}권, 댓글 {}개를 불러왔습니다. (건너뜀 {}권)", path, books, comments, skipped);
    }

    // 문자열 값 (없거나 공백이면 null)
    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        String s = value.asString("").trim();
        return s.isEmpty() ? null : s;
    }

    // ISO 8601 날짜
    private static OffsetDateTime time(JsonNode node, String field) {
        String s = text(node, field);
        if (s == null) {
            return null;
        }
        try {
            return OffsetDateTime.parse(s).withOffsetSameInstant(ZoneOffset.UTC);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
