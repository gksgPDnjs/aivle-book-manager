package com.aivle.bookapp.dto;

import com.aivle.bookapp.domain.Comment;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * 댓글 응답 (COMMENT-01, 02)
 * bookId 는 포함하지 않는다. 날짜는 UTC ISO 8601, 소수초 6자리 + Z
 */
public record CommentResponse(
        String id,
        String author,
        String content,
        String createdAt
) {

    private static final DateTimeFormatter ISO_MICROS =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'");

    public static CommentResponse from(Comment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getAuthor(),
                comment.getContent(),
                format(comment.getCreatedAt())
        );
    }

    private static String format(OffsetDateTime time) {
        return time == null ? null : time.withOffsetSameInstant(ZoneOffset.UTC).format(ISO_MICROS);
    }
}
