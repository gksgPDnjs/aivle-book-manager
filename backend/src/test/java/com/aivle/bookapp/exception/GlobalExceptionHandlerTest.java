package com.aivle.bookapp.exception;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

// 잘못된 주소·메서드·형식 요청이 500 이 아닌 알맞은 상태 코드로 응답하는지 확인
@SpringBootTest
@AutoConfigureMockMvc
class GlobalExceptionHandlerTest {

    @Autowired
    MockMvc mvc;

    // 경로 오타 (/comments → /comment) → 404
    @Test
    void unknownPathTest() throws Exception {
        mvc.perform(get("/books/any-id/comment"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // 지원하지 않는 메서드 → 405 + Allow 헤더
    @Test
    void methodNotAllowedTest() throws Exception {
        mvc.perform(put("/books"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(header().string("Allow", containsString("POST")));
    }

    // JSON 이 아닌 본문 → 415
    @Test
    void unsupportedMediaTypeTest() throws Exception {
        mvc.perform(post("/books").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }

    // JSON 으로 응답할 수 없는 Accept → 406
    @Test
    void notAcceptableTest() throws Exception {
        mvc.perform(get("/books").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable());
    }
}
