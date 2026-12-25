package gt.edu.cunoc.banking.shared.http;

import gt.edu.cunoc.banking.shared.security.ServiceTokens;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.support.RestClientHttpServiceGroupConfigurer;

// Lo que lleva toda llamada a otro servicio: un token de servicio emitido para ese destino y el traceId de la
// petición, para seguirla en los logs de los dos.
@Configuration
class ServiceCallsConfiguration {

    @Bean
    RestClientHttpServiceGroupConfigurer serviceCredentials(ServiceTokens tokens) {
        return groups -> groups.forEachClient((group, client) ->
            client.requestInterceptor((request, body, execution) -> {
                request.getHeaders().setBearerAuth(tokens.issueFor(group.name()));
                String traceId = MDC.get("traceId");
                if (traceId != null) {
                    request.getHeaders().set("X-Trace-Id", traceId);
                }
                return execution.execute(request, body);
            }));
    }
}
