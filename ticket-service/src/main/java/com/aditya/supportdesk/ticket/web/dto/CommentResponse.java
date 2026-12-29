package com.aditya.supportdesk.ticket.web.dto;

import com.aditya.supportdesk.ticket.domain.Comment;
import java.time.Instant;

public record CommentResponse(Long id, String author, String body, Instant createdAt) {

    public static CommentResponse from(Comment c) {
        return new CommentResponse(c.getId(), c.getAuthor(), c.getBody(), c.getCreatedAt());
    }
}
