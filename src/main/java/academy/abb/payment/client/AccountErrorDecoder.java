package academy.abb.payment.client;

import java.io.IOException;

import academy.abb.payment.exception.AccountNotFoundException;
import academy.abb.payment.exception.AccountServiceUnavailableException;
import academy.abb.payment.exception.ForbiddenException;
import academy.abb.payment.exception.UnauthorizedException;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Response;
import feign.codec.ErrorDecoder;

public class AccountErrorDecoder implements ErrorDecoder {
    private static final int MAX_BODY_BYTES = 8_192;
    private static final int MAX_MESSAGE_LENGTH = 300;

    private final ObjectMapper mapper;

    public AccountErrorDecoder(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Exception decode(String methodKey, Response response) {
        return switch (response.status()) {
            case 401 -> new UnauthorizedException(readMessage(response, "Autentifikasiya tələb olunur"));
            case 403 -> new ForbiddenException(readMessage(response, "İcazə yoxdur"));
            case 404 -> new AccountNotFoundException(readMessage(response, "Hesab tapılmadı"));
            default -> new AccountServiceUnavailableException();
        };
    }

    private String readMessage(Response response, String fallback) {
        if (response.body() == null) {
            return fallback;
        }
        try (var stream = response.body().asInputStream()) {
            byte[] body = stream.readNBytes(MAX_BODY_BYTES + 1);
            if (body.length <= MAX_BODY_BYTES) {
                var payload = mapper.readTree(body);
                String message = payload == null ? null : payload.path("message").textValue();
                if (message != null && !message.isBlank() && message.length() <= MAX_MESSAGE_LENGTH
                        && message.codePoints().noneMatch(Character::isISOControl)) {
                    return message;
                }
            }
        } catch (IOException ignored) {
            // An unreadable upstream error still maps by HTTP status.
        }
        return fallback;
    }
}
