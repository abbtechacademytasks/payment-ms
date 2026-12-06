package academy.abb.payment.exception;

import org.springframework.http.HttpStatus;

public class AccountNotFoundException extends PaymentException {
    public AccountNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
