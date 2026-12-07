package com.aivle.bookapp.admin;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.aivle.bookapp.exception.BadRequestException;
import com.aivle.bookapp.exception.TooManyRequestsException;
import com.aivle.bookapp.exception.UnauthorizedException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * 관리자 로그인·세션 관리
 *
 * - 비밀번호: MASTER_PASSWORD (11자 이상, 아이디 없음)
 * - 로그인에 성공하면 HttpSession 에 관리자 표시와 만료 시각을 저장 (브라우저에는 JSESSIONID 쿠키만 감)
 * - 같은 IP 에서 15분 동안 10번 넘게 시도하면 429
 */
@Service
public class AdminAuthService {

    public static final String SESSION_KEY = "ADMIN_EXPIRES_AT";

    private static final int MASTER_MIN_LENGTH = 11;
    private static final int MAX_ATTEMPTS = 10;
    private static final long ATTEMPT_WINDOW_MS = 15 * 60 * 1000L;

    private final String password;
    private final long ttlSeconds;
    private final Clock clock;
    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    private record Attempt(int count, long resetAt) {
    }

    @Autowired
    public AdminAuthService(
            @Value("${app.master-password:}") String password,
            @Value("${app.admin.session-ttl-seconds:3600}") long ttlSeconds) {
        this(password, ttlSeconds, Clock.systemUTC());
    }

    AdminAuthService(String password, long ttlSeconds, Clock clock) {
        this.password = password == null ? "" : password;
        this.ttlSeconds = ttlSeconds;
        this.clock = clock;
    }

    /** 관리자 비밀번호 설정이 제대로 되어 있는지 (미설정·예시값이면 로그인 불가) */
    public boolean isConfigured() {
        return password.length() >= MASTER_MIN_LENGTH
                && !password.startsWith("replace-with");
    }

    /** 로그인: 성공하면 세션 만료 시각(ms) 반환 */
    public AdminSession login(String inputPassword, HttpServletRequest request) {
        if (!isConfigured()) {
            throw new UnauthorizedException("관리자 비밀번호가 설정되지 않았습니다. .env 의 MASTER_PASSWORD 를 11자 이상으로 설정해 주세요.");
        }
        if (inputPassword == null || inputPassword.isEmpty()) {
            throw new BadRequestException("비밀번호를 입력해 주세요.");
        }
        countAttempt(request.getRemoteAddr());

        // 상수 시간 비교 (응답 시간으로 비밀번호를 추측하지 못하게)
        if (!constantTimeEquals(inputPassword, password)) {
            throw new UnauthorizedException("비밀번호가 올바르지 않습니다.");
        }
        attempts.remove(request.getRemoteAddr());

        // 로그인 전 세션을 버리고 새 세션 발급 (세션 고정 공격 방지)
        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = request.getSession(true);
        long expiresAt = clock.millis() + ttlSeconds * 1000;
        session.setAttribute(SESSION_KEY, expiresAt);
        session.setMaxInactiveInterval((int) ttlSeconds);
        return new AdminSession(true, expiresAt);
    }

    /** 현재 요청이 로그인한 관리자인지 확인, 아니면 401 */
    public AdminSession requireSession(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object expiresAt = session == null ? null : session.getAttribute(SESSION_KEY);
        if (!(expiresAt instanceof Long expires) || expires <= clock.millis()) {
            if (session != null) {
                session.invalidate();
            }
            throw new UnauthorizedException("관리자 로그인이 필요합니다.");
        }
        return new AdminSession(true, expires);
    }

    public void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    private void countAttempt(String ip) {
        long now = clock.millis();
        Attempt attempt = attempts.compute(ip, (key, old) ->
                old == null || old.resetAt() <= now
                        ? new Attempt(1, now + ATTEMPT_WINDOW_MS)
                        : new Attempt(old.count() + 1, old.resetAt()));
        if (attempt.count() > MAX_ATTEMPTS) {
            throw new TooManyRequestsException("로그인 시도 횟수를 초과했습니다. 15분 후 다시 시도해 주세요.");
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(sha256(a), sha256(b)); // 길이가 달라도 같은 시간
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
