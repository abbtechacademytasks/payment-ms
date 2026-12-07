package academy.abb.payment.exception;

import java.time.Instant;

import feign.RetryableException;
import feign.codec.DecodeException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(PaymentException.class)
    public ResponseEntity<ApiError> handlePayment(PaymentException failure, HttpServletRequest request) {
        return ResponseEntity.status(failure.status())
                .body(error(failure.status(), failure.getMessage(), request));
    }

    @ExceptionHandler({RetryableException.class, DecodeException.class})
    public ResponseEntity<ApiError> handleFeign(HttpServletRequest request) {
        return handlePayment(new AccountServiceUnavailableException(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception failure, HttpServletRequest request) {
        log.error("Payment request failed ({})", failure.getClass().getSimpleName());
        return ResponseEntity.internalServerError()
                .body(error(HttpStatus.INTERNAL_SERVER_ERROR, "Daxili server xətası", request));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception failure, Object body, HttpHeaders headers,
                                                            HttpStatusCode status, WebRequest request) {
        String message = HttpStatus.valueOf(status.value()).getReasonPhrase();
        if (failure instanceof MethodArgumentNotValidException invalid) {
            var fieldError = invalid.getBindingResult().getFieldError();
            if (fieldError != null) {
                message = fieldError.getField() + ": " + fieldError.getDefaultMessage();
            }
        }
        return new ResponseEntity<>(error(status, message, ((ServletWebRequest) request).getRequest()), headers, status);
    }

    private ApiError error(HttpStatusCode status, String message, HttpServletRequest request) {
        return new ApiError(status.value(), message, Instant.now(), request.getRequestURI());
    }
}
