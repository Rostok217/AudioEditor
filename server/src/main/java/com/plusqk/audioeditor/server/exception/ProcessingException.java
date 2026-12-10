package com.plusqk.audioeditor.server.exception;

public class ProcessingException extends RuntimeException {
    public ProcessingException(String msg) {
        super(msg);
    }

    public ProcessingException(String msg, Throwable cause) {
        super(msg, cause);
    }
}
