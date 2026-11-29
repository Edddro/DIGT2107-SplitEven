package ca.spliteven.digt2107spliteven.service;

import java.util.Objects;

public class PaymentError {

    private final PaymentField field;
    private final String message;

    public PaymentError(PaymentField field, String message) {
        this.field = Objects.requireNonNull(field);
        this.message = Objects.requireNonNull(message);
    }

    public PaymentField getField() {
        return field;
    }

    public String getMessage() {
        return message;
    }
}
