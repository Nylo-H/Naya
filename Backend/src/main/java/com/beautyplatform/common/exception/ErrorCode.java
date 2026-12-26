package com.beautyplatform.common.exception;

public enum ErrorCode {
    RESOURCE_NOT_FOUND(404),
    VALIDATION_ERROR(400),
    INTERNAL_ERROR(500),
    UNAUTHORIZED(401),
    FORBIDDEN(403),
    CONFLICT(409),
    BAD_REQUEST(400);

    private final int httpStatus;

    ErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
