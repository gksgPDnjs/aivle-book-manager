package com.aivle.bookapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * BOOK-03 도서 등록 요청 (POST /books)
 *
 * id, createdAt, updatedAt, passwordHash 는 필드가 없으므로 보내도 무시된다.
 * password, genreApiKey 는 요청에서만 사용하고 저장·응답하지 않는다.
 */
@Getter
@Setter
@NoArgsConstructor
public class BookCreateRequest {

    @NotBlank(message = "도서 제목은 필수입니다.")
    @Size(max = 200, message = "제목은 200자 이하여야 합니다.")
    private String title;

    @NotBlank(message = "도서 저자는 필수입니다.")
    @Size(max = 100, message = "저자는 100자 이하여야 합니다.")
    private String author;

    @NotBlank(message = "도서 본문은 필수입니다.")
    private String content;

    // 선택. 비어 있거나 허용 분야가 아니면 Service 에서 자동 분류
    @Size(max = 50, message = "장르는 50자 이하여야 합니다.")
    private String genre;

    // 선택. 누락/빈 문자열은 표지 없음(NULL)
    private String coverImageUrl;

    // 선택. 누락 시 false
    private Boolean isFavorite;

    // 필수. 8자 이상 (UTF-8 72바이트 상한은 Service 에서 검사)
    @NotBlank(message = "도서 비밀번호는 필수입니다.")
    @Size(min = 8, message = "도서 비밀번호는 8자 이상 입력해 주세요.")
    private String password;

    // 장르 자동 분류가 필요할 때만 사용 (저장·응답·로그 금지)
    private String genreApiKey;
}
