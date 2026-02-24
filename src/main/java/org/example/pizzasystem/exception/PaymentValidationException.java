package org.example.pizzasystem.exception;

import org.springframework.http.HttpStatus;

public class PaymentValidationException extends ApiException {

    public PaymentValidationException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
