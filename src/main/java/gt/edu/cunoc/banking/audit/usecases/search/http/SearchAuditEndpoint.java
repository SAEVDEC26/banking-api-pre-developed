package gt.edu.cunoc.banking.audit.usecases.search.http;

import com.fasterxml.jackson.annotation.JsonRawValue;
import gt.edu.cunoc.banking.audit.core.readmodel.AuditPage;
import gt.edu.cunoc.banking.audit.usecases.search.core.SearchAuditQuery;
import gt.edu.cunoc.banking.audit.usecases.search.core.SearchAuditUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SearchAuditEndpoint {

    private final SearchAuditUseCase useCase;

    SearchAuditEndpoint(SearchAuditUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping(path = "/api/v{version}/audit-events", version = "1")
    public SearchAuditPageResponse search(@Valid SearchAuditRequest request) {
        return SearchAuditWebMapper.toResponse(useCase.execute(SearchAuditWebMapper.toQuery(request)));
    }

    private record SearchAuditRequest(
        @Pattern(regexp = "[A-Za-z]{1,60}", message = "El tipo de evento solo admite letras")
        String type,

        @Min(value = 0, message = "La página debe ser 0 o mayor")
        Integer page,

        @Min(value = 1, message = "El tamaño de página debe ser al menos 1")
        @Max(value = 100, message = "El tamaño de página debe ser como máximo 100")
        Integer size) {
    }

    private record SearchAuditPageResponse(List<SearchAuditResponse> content, PageMetadata page) {

        public record PageMetadata(int size, int number, long totalElements, long totalPages) {
        }
    }

    // El evento ya está guardado como JSON: se escribe tal cual, no como texto escapado.
    private record SearchAuditResponse(Long id, String eventType, String actor, String traceId,
            Instant occurredAt, @JsonRawValue String event) {
    }

    private static final class SearchAuditWebMapper {

        private SearchAuditWebMapper() { }

        static SearchAuditQuery toQuery(SearchAuditRequest request) {
            return new SearchAuditQuery(request.type(), request.page() == null ? 0 : request.page(),
                request.size() == null ? 20 : request.size());
        }

        static SearchAuditPageResponse toResponse(AuditPage page) {
            return new SearchAuditPageResponse(page.content().stream()
                .map(entry -> new SearchAuditResponse(entry.id(), entry.eventType(), entry.actor(),
                    entry.traceId(), entry.occurredAt(), entry.payload()))
                .toList(),
                new SearchAuditPageResponse.PageMetadata(page.size(), page.page(), page.totalElements(),
                    Math.ceilDiv(page.totalElements(), page.size())));
        }
    }
}
