package com.aivle.bookapp.admin;

/**
 * 관리자 세션 응답 {"authenticated": true, "expiresAt": ...}
 * expiresAt 은 epoch 밀리초 (프론트가 남은 시간 계산·자동 로그아웃에 사용)
 */
public record AdminSession(boolean authenticated, long expiresAt) {
}
