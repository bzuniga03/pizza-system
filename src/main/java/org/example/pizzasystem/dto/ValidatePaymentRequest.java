package org.example.pizzasystem.dto;

import jakarta.validation.constraints.NotNull;
import org.example.pizzasystem.domain.PaymentStatus;

public record ValidatePaymentRequest(
        @NotNull PaymentStatus status
) {
}
