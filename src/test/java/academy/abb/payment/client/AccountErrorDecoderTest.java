package academy.abb.payment.client;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Stream;

import academy.abb.payment.exception.AccountNotFoundException;
import academy.abb.payment.exception.AccountServiceUnavailableException;
import academy.abb.payment.exception.ForbiddenException;
import academy.abb.payment.exception.UnauthorizedException;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Request;
import feign.RequestTemplate;
import feign.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class AccountErrorDecoderTest {
    private final AccountErrorDecoder decoder = new AccountErrorDecoder(new ObjectMapper());

    @ParameterizedTest
    @MethodSource("mappedErrors")
    void preservesSafeAccountMessages(int status, Class<? extends RuntimeException> type) {
        Exception exception = decoder.decode("AccountClient#getByAccountNumber", response(status, """
                {"message":"Sorğu qəbul edilmədi"}
                """));

        assertThat(exception).isInstanceOf(type).hasMessage("Sorğu qəbul edilmədi");
    }

    static Stream<Arguments> mappedErrors() {
        return Stream.of(
                Arguments.of(401, UnauthorizedException.class),
                Arguments.of(403, ForbiddenException.class),
                Arguments.of(404, AccountNotFoundException.class));
    }

    @ParameterizedTest
    @ValueSource(ints = {500, 502, 503, 599, 302})
    void mapsUpstreamFailureToSafeUnavailableError(int status) {
        Exception exception = decoder.decode("AccountClient#getByAccountNumber",
                response(status, "{\"message\":\"Internal database information\"}"));

        assertThat(exception).isInstanceOf(AccountServiceUnavailableException.class)
                .hasMessage("Xidmət müvəqqəti olaraq əlçatan deyil");
    }

    @ParameterizedTest
    @ValueSource(ints = {500, 502, 503})
    void preservesPublicAccountMessageOn5xx(int status) {
        String body = """
                {"status":%d,"message":"Internal server error","timestamp":"2026-12-06T12:00:00Z","path":"/accounts/AZ123"}
                """.formatted(status);

        Exception exception = decoder.decode("AccountClient#getByAccountNumber", response(status, body));

        assertThat(exception).isInstanceOf(AccountServiceUnavailableException.class)
                .hasMessage("Internal server error");
    }

    @Test
    void fallsBackOn5xxWhenErrorBodyIsEmptyOrAbsent() {
        assertThat(decoder.decode("AccountClient#getByAccountNumber", response(503, "")))
                .isInstanceOf(AccountServiceUnavailableException.class)
                .hasMessage("Xidmət müvəqqəti olaraq əlçatan deyil");
        assertThat(decoder.decode("AccountClient#getByAccountNumber", response(500, null)))
                .isInstanceOf(AccountServiceUnavailableException.class)
                .hasMessage("Xidmət müvəqqəti olaraq əlçatan deyil");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "<html>404</html>", "null", "{}", "{\"message\":3}", "{\"message\":\"bad\\ntext\"}"})
    void fallsBackWhenErrorBodyHasNoUsableMessage(String body) {
        Exception exception = decoder.decode("AccountClient#getByAccountNumber", response(404, body));

        assertThat(exception).isInstanceOf(AccountNotFoundException.class).hasMessage("Hesab tapılmadı");
    }

    @Test
    void fallsBackWhenErrorBodyIsAbsent() {
        Exception exception = decoder.decode("AccountClient#getByAccountNumber", response(403, null));

        assertThat(exception).isInstanceOf(ForbiddenException.class).hasMessage("İcazə yoxdur");
    }

    private Response response(int status, String body) {
        Request request = Request.create(Request.HttpMethod.GET, "http://localhost/accounts", Map.of(),
                null, StandardCharsets.UTF_8, new RequestTemplate());
        var response = Response.builder().request(request).status(status);
        if (body != null) {
            response.body(body, StandardCharsets.UTF_8);
        }
        return response.build();
    }
}
