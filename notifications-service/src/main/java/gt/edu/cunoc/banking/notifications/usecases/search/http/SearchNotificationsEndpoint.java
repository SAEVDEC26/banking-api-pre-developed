package gt.edu.cunoc.banking.notifications.usecases.search.http;

import gt.edu.cunoc.banking.notifications.core.readmodel.NotificationPage;
import gt.edu.cunoc.banking.notifications.domain.NotificationStatus;
import gt.edu.cunoc.banking.notifications.usecases.search.core.SearchNotificationsQuery;
import gt.edu.cunoc.banking.notifications.usecases.search.core.SearchNotificationsUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SearchNotificationsEndpoint {

    private final SearchNotificationsUseCase useCase;

    SearchNotificationsEndpoint(SearchNotificationsUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping(path = "/api/v{version}/notifications", version = "1")
    public SearchNotificationsPageResponse search(@Valid SearchNotificationsRequest request) {
        return SearchNotificationsWebMapper.toResponse(
            useCase.execute(SearchNotificationsWebMapper.toQuery(request)));
    }

    private record SearchNotificationsRequest(
        @Email(message = "El correo no tiene un formato válido")
        String recipient,

        NotificationStatus status,

        @Min(value = 0, message = "La página debe ser 0 o mayor")
        Integer page,

        @Min(value = 1, message = "El tamaño de página debe ser al menos 1")
        @Max(value = 100, message = "El tamaño de página debe ser como máximo 100")
        Integer size) {
    }

    private record SearchNotificationsPageResponse(List<SearchNotificationsResponse> content, PageMetadata page) {

        public record PageMetadata(int size, int number, long totalElements, long totalPages) {
        }
    }

    // Sin el texto del aviso: para saber si llegó bastan el estado y los intentos.
    private record SearchNotificationsResponse(Long id, String recipient, String kind, NotificationStatus status,
            int attempts, Instant nextAttemptAt, Instant createdAt) {
    }

    private static final class SearchNotificationsWebMapper {

        private SearchNotificationsWebMapper() { }

        static SearchNotificationsQuery toQuery(SearchNotificationsRequest request) {
            return new SearchNotificationsQuery(request.recipient(), request.status(),
                request.page() == null ? 0 : request.page(), request.size() == null ? 20 : request.size());
        }

        static SearchNotificationsPageResponse toResponse(NotificationPage page) {
            return new SearchNotificationsPageResponse(page.content().stream()
                .map(n -> new SearchNotificationsResponse(n.getId(), n.getRecipient(), n.getKind(), n.getStatus(),
                    n.getAttempts(), n.getNextAttemptAt(), n.getCreatedAt()))
                .toList(),
                new SearchNotificationsPageResponse.PageMetadata(page.size(), page.page(), page.totalElements(),
                    Math.ceilDiv(page.totalElements(), page.size())));
        }
    }
}
