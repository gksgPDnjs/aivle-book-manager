package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.exception.ForbiddenException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 도서 비밀번호 처리 (API 명세 4절)
 *
 * - 저장: bcrypt cost 12 로 해시 (평문 저장 금지)
 * - 확인: 도서 비밀번호 또는 MASTER_PASSWORD 중 하나와 일치하면 통과
 * - 해시가 없는 도서(NULL)는 마스터 비밀번호로만 통과
 */
@Service
public class BookPasswordService {

    // bcrypt 는 72바이트까지만 사용하므로 그 이상은 불일치 처리
    public static final int BCRYPT_MAX_BYTES = 72;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);
    private final byte[] masterPassword;

    public BookPasswordService(@Value("${app.master-password:}") String masterPassword) {
        // 마스터 비밀번호는 11자 이상일 때만 사용 (기존 Node 서버와 동일 기준)
        this.masterPassword = (masterPassword != null && masterPassword.length() >= 11)
                ? masterPassword.getBytes(StandardCharsets.UTF_8)
                : null;
    }

    /** 등록 시 비밀번호 해시 생성 */
    public String hash(String rawPassword) {
        return encoder.encode(rawPassword);
    }

    /** 비밀번호가 맞는지 확인 (도서 비밀번호 또는 마스터) */
    public boolean matches(Book book, String rawPassword) {
        if (rawPassword == null || rawPassword.isEmpty()) {
            return false;
        }

        byte[] input = rawPassword.getBytes(StandardCharsets.UTF_8);

        // 마스터 비밀번호 비교 (상수 시간 비교)
        if (masterPassword != null && MessageDigest.isEqual(masterPassword, input)) {
            return true;
        }

        String hash = book.getPasswordHash();
        if (hash == null || input.length > BCRYPT_MAX_BYTES) {
            return false;
        }

        return encoder.matches(rawPassword, hash);
    }

    /** 일치하지 않으면 403 */
    public void verifyOrThrow(Book book, String rawPassword) {
        if (!matches(book, rawPassword)) {
            throw new ForbiddenException("비밀번호가 올바르지 않습니다.");
        }
    }
}
