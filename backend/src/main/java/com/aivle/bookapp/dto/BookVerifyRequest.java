package com.aivle.bookapp.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.nio.charset.StandardCharsets;

/**
 * AUTH-BOOK-01 도서 비밀번호 확인 요청 (POST /books/{id}/verify)
 * 비밀번호는 trim 하지 않는다.
 */
@Getter
@Setter
@NoArgsConstructor
public class BookVerifyRequest {

    @NotEmpty(message = "비밀번호를 입력해 주세요.")
    private String password;

    @JsonIgnore
    @AssertTrue(message = "비밀번호가 너무 깁니다.")
    public boolean isPasswordWithinLimit() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 1024;
    }
}
