package gt.edu.cunoc.banking.accounts.infrastructure.http;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.service.registry.ImportHttpServices;

@Configuration
@ImportHttpServices(group = "accounts-service", types = IAccountsClient.class)
class AccountsClientConfiguration {
}
