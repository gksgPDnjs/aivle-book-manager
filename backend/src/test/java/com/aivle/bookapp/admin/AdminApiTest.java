package com.aivle.bookapp.admin;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "app.master-password=test-master-password")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AdminApiTest {

    @Autowired
    MockMvc mvc;

    private MockHttpSession login() throws Exception {
        return (MockHttpSession) mvc.perform(post("/admin/login")
                        .header("X-Admin-Request", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"test-master-password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andReturn().getRequest().getSession(false);
    }

    @Test
    void loginSessionStatsLogout() throws Exception {
        MockHttpSession session = login();

        mvc.perform(get("/admin/session").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresAt").isNumber());

        mvc.perform(post("/books").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"t\",\"author\":\"a\",\"content\":\"c\",\"genre\":\"과학\",\"password\":\"book-password\"}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/admin/stats").param("period", "7").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.withoutCover").value(1))
                .andExpect(jsonPath("$.byCategory[0].label").value("과학"))
                .andExpect(jsonPath("$.weekdays.length()").value(7))
                .andExpect(jsonPath("$.recentBooks[0].title").value("t"));

        mvc.perform(post("/admin/logout").header("X-Admin-Request", "1").session(session))
                .andExpect(status().isNoContent());
        mvc.perform(get("/admin/session").session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordIs401() throws Exception {
        mvc.perform(post("/admin/login").header("X-Admin-Request", "1")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("비밀번호가 올바르지 않습니다."));
    }

    @Test
    void missingFieldsIs400() throws Exception {
        mvc.perform(post("/admin/login").header("X-Admin-Request", "1")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void notLoggedInIs401() throws Exception {
        mvc.perform(get("/admin/session")).andExpect(status().isUnauthorized());
        mvc.perform(get("/admin/stats")).andExpect(status().isUnauthorized());
    }

    @Test
    void badPeriodIs400() throws Exception {
        mvc.perform(get("/admin/stats").param("period", "999").session(login()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tooManyAttemptsIs429() throws Exception {
        for (int i = 0; i < 10; i++) {
            mvc.perform(post("/admin/login").header("X-Admin-Request", "1")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"password\":\"wrong-password\"}"));
        }
        mvc.perform(post("/admin/login").header("X-Admin-Request", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"test-master-password\"}"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void loginWithoutAdminHeaderIs403() throws Exception {
        mvc.perform(post("/admin/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"test-master-password\"}"))
                .andExpect(status().isForbidden());
    }
}
