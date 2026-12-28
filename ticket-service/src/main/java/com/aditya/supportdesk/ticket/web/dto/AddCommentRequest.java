package com.aditya.supportdesk.ticket.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddCommentRequest(
        @NotBlank @Email String author,
        @NotBlank @Size(max = 5000) String body) {}
