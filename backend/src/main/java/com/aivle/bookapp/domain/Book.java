package com.aivle.bookapp.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "books")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Book {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(length = 36)
    private String id;

    // 도서 제목
    @NotBlank(message = "도서 제목은 필수입니다.")
    @Size(max = 200, message = "제목은 200자 이하여야 합니다.")
    @Column(nullable = false, length = 200)
    private String title;

    // 도서 본문
    @NotBlank(message = "도서 본문은 필수입니다.")
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    // 표지 이미지
    @Column(name = "cover_image_url", columnDefinition = "TEXT")
    private String coverImageUrl;

    // 도서 등록일
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    // 도서 수정일
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    // 도서 저자
    @NotBlank(message = "도서 저자는 필수입니다.")
    @Size(max = 100, message = "저자는 100자 이하여야 합니다.")
    @Column(nullable = false, length = 100)
    private String author;

    // 도서 분야
    @Size(max = 50, message = "장르는 50자 이하여야 합니다.")
    @Column(length = 50)
    private String genre;

    // 즐겨찾기 여부
    @Column(name = "is_favorite", nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean isFavorite;

    // 도서 비밀번호
    @JsonIgnore
    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    // 최초 도서 등록 실행
    @PrePersist
    public void prePersist() {

        OffsetDateTime now =
                OffsetDateTime.now(ZoneOffset.UTC);

        if (createdAt == null) {
            createdAt = now;
        }

        if (updatedAt == null) {
            updatedAt = now;
        }

        if (isFavorite == null) {
            isFavorite = false;
        }
    }

    // 도서 정보 변경 실행
    @PreUpdate
    public void preUpdate() {

        updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }
}
