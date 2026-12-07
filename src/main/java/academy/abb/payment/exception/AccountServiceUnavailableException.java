package academy.abb.payment.exception;

import org.springframework.http.HttpStatus;

public class AccountServiceUnavailableException extends PaymentException {
    public AccountServiceUnavailableException() {
        super(HttpStatus.SERVICE_UNAVAILABLE, "Xidmət müvəqqəti olaraq əlçatan deyil");
    }
}
