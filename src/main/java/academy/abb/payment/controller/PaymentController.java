package academy.abb.payment.controller;

import java.net.URI;
import java.util.List;

import academy.abb.payment.dto.CreatePaymentRequest;
import academy.abb.payment.dto.PaymentDto;
import academy.abb.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
@SecurityRequirement(name = "bearerAuth")
public class PaymentController {
    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<PaymentDto> create(@Valid @RequestBody CreatePaymentRequest request) {
        PaymentDto payment = service.create(request);
        return ResponseEntity.created(URI.create("/api/payments/" + payment.id())).body(payment);
    }

    @GetMapping("/{id}")
    public PaymentDto get(@PathVariable @Positive long id) {
        return service.get(id);
    }

    @GetMapping
    public List<PaymentDto> list(@RequestParam @Pattern(regexp = "AZ[0-9]{16}") String accountNumber) {
        return service.list(accountNumber);
    }
}
