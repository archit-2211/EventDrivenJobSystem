package com.portfolio.jobs.worker.exception;

public class JobProcessingException extends RuntimeException {
    public JobProcessingException(String message, Throwable cause) {
        super(message, cause);
    }

    public JobProcessingException(String message) {
        super(message);
    }
}
