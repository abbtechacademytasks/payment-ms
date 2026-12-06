package academy.abb.payment.repository;

import java.util.List;

import academy.abb.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByAccountIdOrderByIdAsc(long accountId);
}
