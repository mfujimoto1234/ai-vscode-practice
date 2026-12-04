package com.example.backend.common;

import java.util.List;

public class ApiError {

    private final int status;
    private final String error;
    private final String message;
    private final String path;
    private final List<ApiFieldError> errors;

    public ApiError(int status, String error, String message, String path, List<ApiFieldError> errors) {
        this.status = status;
        this.error = error;
        this.message = message;
        this.path = path;
        this.errors = List.copyOf(errors);
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public String getPath() {
        return path;
    }

    public List<ApiFieldError> getErrors() {
        return errors;
    }
}
