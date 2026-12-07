package academy.abb.payment.exception;

import org.springframework.http.HttpStatus;

public class ForbiddenException extends PaymentException {
    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
