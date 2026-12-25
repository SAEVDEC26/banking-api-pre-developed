package gt.edu.cunoc.banking.reports.usecases.dailyactivity.http;

import gt.edu.cunoc.banking.reports.usecases.dailyactivity.core.DailyActivityQuery;
import gt.edu.cunoc.banking.reports.usecases.dailyactivity.core.DailyActivityResult;
import gt.edu.cunoc.banking.reports.usecases.dailyactivity.core.DailyActivityUseCase;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class DailyActivityEndpoint {

    private final DailyActivityUseCase useCase;

    DailyActivityEndpoint(DailyActivityUseCase useCase) {
        this.useCase = useCase;
    }

    // Sin fecha: el día actual del banco.
    @GetMapping(path = "/api/v{version}/reports/daily-activity", version = "1")
    public DailyActivityResponse dailyActivity(
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate day = date == null ? LocalDate.now(ZoneId.of("America/Guatemala")) : date;
        return DailyActivityWebMapper.toResponse(useCase.execute(new DailyActivityQuery(day)));
    }

    private record DailyActivityResponse(LocalDate date, Instant lastUpdatedAt, List<Line> lines) {

        public record Line(String operation, String currency, long count, BigDecimal amount) {
        }
    }

    private static final class DailyActivityWebMapper {

        private DailyActivityWebMapper() { }

        static DailyActivityResponse toResponse(DailyActivityResult result) {
            return new DailyActivityResponse(result.date(), result.lastUpdatedAt(), result.lines().stream()
                .map(line -> new DailyActivityResponse.Line(line.operation(), line.currency(),
                    line.operationCount(), line.totalAmount()))
                .toList());
        }
    }
}
