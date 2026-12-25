package gt.edu.cunoc.banking.shared;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// instance permite ver cuál de las instancias respondió cuando hay más de una detrás del balanceador.
@RestController
public class StatusController {

    private final String service;
    private final String instance;

    StatusController(@Value("${spring.application.name}") String service,
            @Value("${eureka.instance.instance-id:local}") String instance) {
        this.service = service;
        this.instance = instance;
    }

    @GetMapping(path = "/api/v{version}/status", version = "1")
    public Map<String, String> status() {
        return Map.of("status", "ok", "service", service, "instance", instance);
    }
}
