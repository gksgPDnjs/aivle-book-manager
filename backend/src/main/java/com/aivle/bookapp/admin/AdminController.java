package com.aivle.bookapp.admin;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aivle.bookapp.exception.ForbiddenException;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

/**
 * 관리자 API (프론트 admin-api.js 가 호출)
 *
 * POST /admin/login    관리자 비밀번호(MASTER_PASSWORD) 로그인 → 세션 쿠키 발급
 * GET  /admin/session  로그인 상태 확인 (401 이면 로그인 화면으로)
 * POST /admin/logout   로그아웃 (204)
 * GET  /admin/stats    대시보드 통계 (?period=all|7|30&category=분야)
 *
 * login 을 뺀 나머지는 AdminInterceptor 가 먼저 로그인 여부를 검사합니다.
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminAuthService adminAuthService;
    private final AdminStatsService adminStatsService;

    @PostMapping("/login")
    public ResponseEntity<AdminSession> login(
            @RequestBody(required = false) AdminLoginRequest body,
            HttpServletRequest request) {
        if (!"1".equals(request.getHeader("X-Admin-Request"))) {
            throw new ForbiddenException("인증 요청 형식을 확인해 주세요.");
        }
        AdminSession session = adminAuthService.login(body == null ? null : body.password(), request);
        return ResponseEntity.ok().header("Cache-Control", "no-store").body(session);
    }

    @GetMapping("/session")
    public ResponseEntity<AdminSession> session(HttpServletRequest request) {
        return ResponseEntity.ok(adminAuthService.requireSession(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        adminAuthService.logout(request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stats")
    public ResponseEntity<AdminStatsService.Stats> stats(
            @RequestParam(defaultValue = "all") String period,
            @RequestParam(defaultValue = "") String category) {
        return ResponseEntity.ok(adminStatsService.build(period, category));
    }
}
