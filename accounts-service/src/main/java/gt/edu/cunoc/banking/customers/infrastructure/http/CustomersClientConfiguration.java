package gt.edu.cunoc.banking.customers.infrastructure.http;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.service.registry.ImportHttpServices;

@Configuration
@ImportHttpServices(group = "customers-service", types = ICustomersClient.class)
class CustomersClientConfiguration {
}
