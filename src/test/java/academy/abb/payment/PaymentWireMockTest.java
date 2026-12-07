package academy.abb.payment;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import academy.abb.payment.dto.CreatePaymentRequest;
import academy.abb.payment.entity.Currency;
import academy.abb.payment.entity.Payment;
import academy.abb.payment.repository.PaymentRepository;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.http.Fault;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.absent;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration"
})
@AutoConfigureMockMvc
class PaymentWireMockTest {
    private static final WireMockServer ACCOUNTS = new WireMockServer(options().dynamicPort());
    private static final String NUMBER = "AZ0000000000000001";
    private static final String ACCOUNT_PATH = "/api/accounts/by-number/" + NUMBER;
    private static final String PAYMENTS_PATH = "/api/payments";
    private static final String TOKEN = "Bearer synthetic.Test.Token";
    private static final String REQUEST_ID = "task26-wiremock-01";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PaymentRepository payments;

    @DynamicPropertySource
    static void accountUrl(DynamicPropertyRegistry registry) {
        ACCOUNTS.start();
        registry.add("account-service.url", ACCOUNTS::baseUrl);
    }

    @AfterAll
    static void shutdownWireMock() {
        ACCOUNTS.stop();
    }

    @BeforeEach
    void resetWireMock() {
        ACCOUNTS.resetAll();
    }

    @Test
    void relaysBothHeadersAndReturnsCompletedPayment() throws Exception {
        stubAccount("ACTIVE", "AZN");
        when(payments.save(any(Payment.class))).thenAnswer(call -> {
            Payment payment = call.getArgument(0);
            ReflectionTestUtils.setField(payment, "id", 21L);
            return payment;
        });

        submit(TOKEN, REQUEST_ID)
                .andExpect(status().isCreated())
                .andExpect(header().string("X-Request-Id", REQUEST_ID))
                .andExpect(header().string("Location", PAYMENTS_PATH + "/21"))
                .andExpect(jsonPath("$.accountId").value(1))
                .andExpect(jsonPath("$.accountNumber").value(NUMBER))
                .andExpect(jsonPath("$.currency").value("AZN"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
        ACCOUNTS.verify(getRequestedFor(com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo(ACCOUNT_PATH))
                .withHeader("Authorization", equalTo(TOKEN))
                .withHeader("X-Request-Id", equalTo(REQUEST_ID)));
    }

    @Test
    void leavesAuthorizationAbsentAndReusesGeneratedRequestId() throws Exception {
        stubError(401, "Autentifikasiya tələb olunur");

        var response = submit(null, null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Autentifikasiya tələb olunur"))
                .andExpect(jsonPath("$.timestamp").isString())
                .andExpect(jsonPath("$.path").value(PAYMENTS_PATH))
                .andReturn().getResponse();
        String requestId = response.getHeader("X-Request-Id");
        assertThat(UUID.fromString(requestId)).isNotNull();
        ACCOUNTS.verify(getRequestedFor(com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo(ACCOUNT_PATH))
                .withHeader("Authorization", absent())
                .withHeader("X-Request-Id", equalTo(requestId)));
        verifyNoInteractions(payments);
    }

    @Test
    void returnsAccountNotFoundMessage() throws Exception {
        stubError(404, "Hesab tapılmadı: " + NUMBER);

        submit(TOKEN, REQUEST_ID)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Hesab tapılmadı: " + NUMBER));
        verifyNoInteractions(payments);
    }

    @Test
    void doesNotSavePaymentWhenAccountIsBlocked() throws Exception {
        stubAccount("BLOCKED", "AZN");

        submit(TOKEN, REQUEST_ID).andExpect(status().isBadRequest());
        verifyNoInteractions(payments);
    }

    @Test
    void doesNotSavePaymentWhenCurrenciesDiffer() throws Exception {
        stubAccount("ACTIVE", "USD");

        submit(TOKEN, REQUEST_ID).andExpect(status().isBadRequest());
        verifyNoInteractions(payments);
    }

    @Test
    void returns503WhenAccountServiceReturns500() throws Exception {
        stubError(500, "Internal detail");

        submit(TOKEN, REQUEST_ID)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("Xidmət müvəqqəti olaraq əlçatan deyil"));
        verifyNoInteractions(payments);
    }

    @Test
    void returns503WhenConnectionBreaks() throws Exception {
        ACCOUNTS.stubFor(get(ACCOUNT_PATH).willReturn(aResponse().withFault(Fault.EMPTY_RESPONSE)));

        submit(TOKEN, REQUEST_ID)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
        verifyNoInteractions(payments);
    }

    @Test
    void checksOwnershipBeforeReturningPaymentById() throws Exception {
        stubError(403, "İcazə yoxdur");
        when(payments.findById(21L)).thenReturn(Optional.of(payment()));

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(PAYMENTS_PATH + "/21")
                        .header("Authorization", TOKEN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("İcazə yoxdur"));
    }

    @Test
    void authorizesAccountBeforeListingItsPaymentHistory() throws Exception {
        stubAccount("CLOSED", "AZN");
        when(payments.findByAccountIdOrderByIdAsc(1L)).thenReturn(List.of(payment()));

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(PAYMENTS_PATH)
                        .param("accountNumber", NUMBER)
                        .header("Authorization", TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(21))
                .andExpect(jsonPath("$[0].accountId").value(1))
                .andExpect(jsonPath("$[0].status").value("COMPLETED"));
    }

    private Payment payment() {
        Payment payment = new Payment(1, new CreatePaymentRequest(NUMBER, new BigDecimal("12.50"), Currency.AZN, null));
        ReflectionTestUtils.setField(payment, "id", 21L);
        return payment;
    }

    private ResultActions submit(String token, String requestId) throws Exception {
        var request = post(PAYMENTS_PATH).contentType(MediaType.APPLICATION_JSON).content("""
                {"accountNumber":"%s","amount":12.50,"currency":"AZN","description":"WireMock demo"}
                """.formatted(NUMBER));
        if (token != null) {
            request.header("Authorization", token);
        }
        if (requestId != null) {
            request.header("X-Request-Id", requestId);
        }
        return mvc.perform(request);
    }

    private void stubAccount(String status, String currency) {
        ACCOUNTS.stubFor(get(ACCOUNT_PATH).willReturn(aResponse().withHeader("Content-Type", "application/json")
                .withBody("""
                        {"id":1,"accountNumber":"%s","status":"%s","currency":"%s"}
                        """.formatted(NUMBER, status, currency))));
    }

    private void stubError(int status, String message) {
        ACCOUNTS.stubFor(get(ACCOUNT_PATH).willReturn(aResponse().withStatus(status)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"message\":\"%s\"}".formatted(message))));
    }
}
