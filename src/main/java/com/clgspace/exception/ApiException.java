package com.clgspace.exception;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {
    public final HttpStatus status;
    public ApiException(HttpStatus status, String message) { super(message); this.status = status; }
    public static ApiException bad(String m) { return new ApiException(HttpStatus.BAD_REQUEST, m); }
    public static ApiException forbidden() { return new ApiException(HttpStatus.FORBIDDEN, "You are not allowed to do this"); }
    public static ApiException notFound() { return new ApiException(HttpStatus.NOT_FOUND, "Not found"); }
    public static ApiException conflict(String m) { return new ApiException(HttpStatus.CONFLICT, m); }
}
