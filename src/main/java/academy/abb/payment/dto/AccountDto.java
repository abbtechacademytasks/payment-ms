package academy.abb.payment.dto;

import academy.abb.payment.entity.Currency;

public record AccountDto(Long id, String accountNumber, String status, Currency currency) {
}
