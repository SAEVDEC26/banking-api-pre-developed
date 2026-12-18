package gt.edu.cunoc.banking.shared;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StatusController {
    @GetMapping(path = "/api/v{version}/status", version = "1")
    public Map<String, String> status() {
        return Map.of("status", "ok", "service", "banking-api");
    }
}
