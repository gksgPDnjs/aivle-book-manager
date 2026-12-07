package com.aivle.bookapp.exception;

// 외부 AI API 호출 실패 → 502 (응답 오류·잘못된 결과), 시간 초과면 504
public class ExternalApiException extends RuntimeException {

    private final boolean timeout;

    public ExternalApiException(String message, boolean timeout) {
        super(message);
        this.timeout = timeout;
    }

    public boolean isTimeout() {
        return timeout;
    }
}
