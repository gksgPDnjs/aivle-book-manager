package com.aivle.bookapp.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import lombok.Getter;

import java.util.HashSet;
import java.util.Set;

/**
 * BOOK-04 도서 부분 수정 요청 (PATCH /books/{id})
 *
 * 수정 가능 필드: title, author, content, genre, coverImageUrl
 * - 보내지 않은 필드 → 기존 값 유지
 * - genre / coverImageUrl 을 null 또는 "" 로 보냄 → NULL 로 비움
 * - title / author / content 를 null 또는 공백으로 보냄 → 400
 *
 * "안 보냄"과 "null 로 보냄"을 구분하기 위해, JSON 에 키가 있으면
 * setter 가 호출되는 점을 이용해 보낸 필드 이름을 기록한다.
 */
@Getter
public class BookUpdateRequest {

    @Size(max = 200, message = "제목은 200자 이하여야 합니다.")
    private String title;

    @Size(max = 100, message = "저자는 100자 이하여야 합니다.")
    private String author;

    private String content;

    @Size(max = 50, message = "장르는 50자 이하여야 합니다.")
    private String genre;

    private String coverImageUrl;

    @JsonIgnore
    private final Set<String> presentFields = new HashSet<>();

    public void setTitle(String title) {
        this.title = title;
        presentFields.add("title");
    }

    public void setAuthor(String author) {
        this.author = author;
        presentFields.add("author");
    }

    public void setContent(String content) {
        this.content = content;
        presentFields.add("content");
    }

    public void setGenre(String genre) {
        this.genre = genre;
        presentFields.add("genre");
    }

    public void setCoverImageUrl(String coverImageUrl) {
        this.coverImageUrl = coverImageUrl;
        presentFields.add("coverImageUrl");
    }

    /** 요청 JSON 에 해당 키가 있었는지 (값이 null 이어도 true) */
    public boolean has(String field) {
        return presentFields.contains(field);
    }

    // ===== 입력 검증 (보낸 필드만 검사) =====

    @JsonIgnore
    @AssertTrue(message = "도서 제목은 비울 수 없습니다.")
    public boolean isTitleValid() {
        return !has("title") || (title != null && !title.isBlank());
    }

    @JsonIgnore
    @AssertTrue(message = "도서 저자는 비울 수 없습니다.")
    public boolean isAuthorValid() {
        return !has("author") || (author != null && !author.isBlank());
    }

    @JsonIgnore
    @AssertTrue(message = "도서 본문은 비울 수 없습니다.")
    public boolean isContentValid() {
        return !has("content") || (content != null && !content.isBlank());
    }

    @JsonIgnore
    @AssertTrue(message = "수정할 항목이 없습니다.")
    public boolean isNotEmpty() {
        return !presentFields.isEmpty();
    }
}
