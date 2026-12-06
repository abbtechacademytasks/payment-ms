package academy.abb.payment.service;

import java.util.List;

import academy.abb.payment.client.AccountClient;
import academy.abb.payment.dto.AccountDto;
import academy.abb.payment.dto.CreatePaymentRequest;
import academy.abb.payment.dto.PaymentDto;
import academy.abb.payment.entity.Payment;
import academy.abb.payment.exception.AccountServiceUnavailableException;
import academy.abb.payment.exception.PaymentException;
import academy.abb.payment.repository.PaymentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class PaymentService {
    private final AccountClient accounts;
    private final PaymentRepository payments;

    public PaymentService(AccountClient accounts, PaymentRepository payments) {
        this.accounts = accounts;
        this.payments = payments;
    }

    public PaymentDto create(CreatePaymentRequest request) {
        AccountDto account = lookupAccount(request.accountNumber());
        if (!"ACTIVE".equals(account.status())) {
            throw new PaymentException(HttpStatus.BAD_REQUEST, "Hesab aktiv deyil");
        }
        if (account.currency() != request.currency()) {
            throw new PaymentException(HttpStatus.BAD_REQUEST, "Ödənişin valyutası hesabın valyutasına uyğun deyil");
        }
        return payments.save(new Payment(account.id(), request)).toDto();
    }

    public PaymentDto get(long id) {
        PaymentDto payment = payments.findById(id)
                .orElseThrow(() -> new PaymentException(HttpStatus.NOT_FOUND, "Ödəniş tapılmadı"))
                .toDto();
        AccountDto account = lookupAccount(payment.accountNumber());
        if (account.id() != payment.accountId()) {
            throw new PaymentException(HttpStatus.NOT_FOUND, "Ödəniş tapılmadı");
        }
        return payment;
    }

    public List<PaymentDto> list(String accountNumber) {
        AccountDto account = lookupAccount(accountNumber);
        return payments.findByAccountIdOrderByIdAsc(account.id()).stream()
                .map(Payment::toDto)
                .toList();
    }

    private AccountDto lookupAccount(String accountNumber) {
        AccountDto account = accounts.getByAccountNumber(accountNumber);
        if (account == null || account.id() == null || account.id() <= 0
                || !accountNumber.equals(account.accountNumber()) || account.status() == null
                || account.currency() == null) {
            throw new AccountServiceUnavailableException();
        }
        return account;
    }
}
