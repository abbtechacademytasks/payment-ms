package academy.abb.payment.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import academy.abb.payment.dto.CreatePaymentRequest;
import academy.abb.payment.dto.PaymentDto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "payments")
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private long accountId;

    @Column(nullable = false, length = 20)
    private String accountNumber;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 3)
    private Currency currency;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected Payment() {
    }

    public Payment(long accountId, CreatePaymentRequest request) {
        this.accountId = accountId;
        this.accountNumber = request.accountNumber();
        this.amount = request.amount();
        this.currency = request.currency();
        this.description = request.description();
        this.status = PaymentStatus.COMPLETED;
        this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    public PaymentDto toDto() {
        return new PaymentDto(id, accountId, accountNumber, amount, currency, description, status,
                createdAt.toInstant(ZoneOffset.UTC));
    }
}
