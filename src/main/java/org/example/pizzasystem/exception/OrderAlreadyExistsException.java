package org.example.pizzasystem.exception;

import org.springframework.http.HttpStatus;

public class OrderAlreadyExistsException extends ApiException {

    public OrderAlreadyExistsException(String orderId) {
        super(HttpStatus.CONFLICT, "Order already exists: " + orderId);
    }
}
