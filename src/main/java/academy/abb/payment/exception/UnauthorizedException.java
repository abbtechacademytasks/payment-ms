package academy.abb.payment.exception;

import org.springframework.http.HttpStatus;

public class UnauthorizedException extends PaymentException {
    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, message);
    }
}
