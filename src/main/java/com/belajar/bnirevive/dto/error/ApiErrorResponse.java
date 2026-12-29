package com.belajar.bnirevive.dto.error;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Bentuk respons error yang seragam untuk seluruh API.
 * Gunakan {@code message} sebagai pesan yang aman ditampilkan ke pengguna.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorResponse(
        int status,
        String message,
        List<FieldValidationError> errors,
        String path
) {
    public ApiErrorResponse(int status, String message, String path) {
        this(status, message, null, path);
    }

    public record FieldValidationError(String field, String message) {
    }
}
