package academy.abb.payment.dto;

import java.math.BigDecimal;
import java.time.Instant;

import academy.abb.payment.entity.Currency;
import academy.abb.payment.entity.PaymentStatus;

public record PaymentDto(Long id, long accountId, String accountNumber, BigDecimal amount,
                         Currency currency, String description, PaymentStatus status, Instant createdAt) {
}
