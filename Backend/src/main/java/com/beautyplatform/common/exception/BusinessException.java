package com.beautyplatform.common.exception;

public class BusinessException extends RuntimeException {

    private final String messageKey;
    private final ErrorCode errorCode;

    public BusinessException(String messageKey, ErrorCode errorCode) {
        super(messageKey);
        this.messageKey = messageKey;
        this.errorCode = errorCode;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
