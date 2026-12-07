package com.aivle.bookapp.admin;

import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import com.aivle.bookapp.exception.ForbiddenException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * /admin/** 요청 검사 (/admin/login 은 WebConfig 에서 제외)
 *
 * - 로그인 세션이 없거나 만료되면 401
 * - GET 이 아닌 요청은 X-Admin-Request: 1 헤더가 있어야 함 (다른 사이트의 폼 전송 차단)
 */
@Component
@RequiredArgsConstructor
public class AdminInterceptor implements HandlerInterceptor {

    private final AdminAuthService adminAuthService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (CorsUtils.isPreFlightRequest(request)) {
            return true; // CORS 사전 요청은 통과
        }
        response.setHeader("Cache-Control", "no-store");
        if (!"GET".equals(request.getMethod()) && !"1".equals(request.getHeader("X-Admin-Request"))) {
            throw new ForbiddenException("인증 요청 형식을 확인해 주세요.");
        }
        adminAuthService.requireSession(request);
        return true;
    }
}
