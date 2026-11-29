package ca.spliteven.digt2107spliteven.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PaymentValidation {

    private final List<PaymentError> errors;

    public PaymentValidation(List<PaymentError> errors) {
        this.errors = Collections.unmodifiableList(new ArrayList<>(errors));
    }

    public boolean isValid() {
        return errors.isEmpty();
    }

    public List<PaymentError> getErrors() {
        return errors;
    }

    public String messageFor(PaymentField field) {
        for (PaymentError error : errors) {
            if (error.getField() == field) {
                return error.getMessage();
            }
        }
        return null;
    }
}
