package com.aivle.bookapp.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 댓글 등록 요청 (COMMENT-02)
 * content 만 받는다. 작성자는 서버가 '익명 사용자'로 지정한다.
 */
@Getter
@Setter
@NoArgsConstructor
public class CommentCreateRequest {

    public static final int MAX_CONTENT_LENGTH = 500;

    @NotBlank(message = "댓글 내용을 입력해 주세요.")
    private String content;

    // trim 후 500자 이하 (앞뒤 공백은 길이에 포함하지 않음)
    @JsonIgnore
    @AssertTrue(message = "댓글은 500자 이하로 입력해 주세요.")
    public boolean isContentWithinLimit() {
        return content == null || content.trim().length() <= MAX_CONTENT_LENGTH;
    }
}
