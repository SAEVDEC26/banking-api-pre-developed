package gt.edu.cunoc.banking.reports.usecases.dailyactivity.core;

import gt.edu.cunoc.banking.reports.core.port.out.IDailyActivityRepository;
import gt.edu.cunoc.banking.reports.core.readmodel.DailyActivityLine;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DailyActivityUseCase {

    private final IDailyActivityRepository activity;

    public DailyActivityUseCase(IDailyActivityRepository activity) {
        this.activity = activity;
    }

    @Transactional(readOnly = true)
    public DailyActivityResult execute(DailyActivityQuery query) {
        List<DailyActivityLine> lines = activity.findByDate(query.date());
        Instant lastUpdate = lines.stream().map(DailyActivityLine::updatedAt)
            .max(Comparator.naturalOrder()).orElse(null);
        return new DailyActivityResult(query.date(), lastUpdate, lines);
    }
}
