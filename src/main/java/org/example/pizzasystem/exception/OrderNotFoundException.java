package org.example.pizzasystem.exception;

import org.springframework.http.HttpStatus;

public class OrderNotFoundException extends ApiException {

    public OrderNotFoundException(String orderId) {
        super(HttpStatus.NOT_FOUND, "Order not found: " + orderId);
    }
}
