package org.example.pizzasystem.exception;

import org.springframework.http.HttpStatus;

public class WorkflowServiceException extends ApiException {

    public WorkflowServiceException(String message) {
        super(HttpStatus.SERVICE_UNAVAILABLE, message);
    }

    public WorkflowServiceException(String message, Throwable cause) {
        super(HttpStatus.SERVICE_UNAVAILABLE, message, cause);
    }
}
