package academy.abb.payment.client;

import academy.abb.payment.config.AccountClientConfig;
import academy.abb.payment.dto.AccountDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "account-ms", url = "${account-service.url}", configuration = AccountClientConfig.class)
public interface AccountClient {
    @GetMapping("/api/accounts/by-number/{accountNumber}")
    AccountDto getByAccountNumber(@PathVariable("accountNumber") String accountNumber);
}
