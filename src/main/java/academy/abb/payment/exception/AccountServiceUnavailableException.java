package academy.abb.payment.exception;

import org.springframework.http.HttpStatus;

public class AccountServiceUnavailableException extends PaymentException {
    public static final String DEFAULT_MESSAGE = "Xidmət müvəqqəti olaraq əlçatan deyil";

    public AccountServiceUnavailableException() {
        super(HttpStatus.SERVICE_UNAVAILABLE, DEFAULT_MESSAGE);
    }

    public AccountServiceUnavailableException(String message) {
        super(HttpStatus.SERVICE_UNAVAILABLE, message);
    }
}
