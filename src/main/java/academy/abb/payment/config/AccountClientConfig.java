package academy.abb.payment.config;

import java.util.UUID;

import academy.abb.payment.client.AccountErrorDecoder;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Logger;
import feign.RequestInterceptor;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public class AccountClientConfig {
    @Bean
    public RequestInterceptor authRelayInterceptor() {
        return template -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
                var request = attributes.getRequest();
                String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
                if (authorization != null) {
                    template.header(HttpHeaders.AUTHORIZATION, authorization);
                }
                template.header(RequestIdFilter.HEADER, RequestIdFilter.resolve(request));
            } else {
                template.header(RequestIdFilter.HEADER, UUID.randomUUID().toString());
            }
        };
    }

    @Bean
    public ErrorDecoder accountErrorDecoder(ObjectMapper mapper) {
        return new AccountErrorDecoder(mapper);
    }

    @Bean
    public Logger.Level accountFeignLogLevel() {
        return Logger.Level.BASIC;
    }
}
