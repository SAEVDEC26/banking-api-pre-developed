package gt.edu.cunoc.banking.customers.usecases.list.http;

import gt.edu.cunoc.banking.customers.core.readmodel.CustomerPage;
import gt.edu.cunoc.banking.customers.usecases.list.core.ListCustomersQuery;
import gt.edu.cunoc.banking.customers.usecases.list.core.ListCustomersUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ListCustomersEndpoint {
    private final ListCustomersUseCase useCase;

    ListCustomersEndpoint(ListCustomersUseCase useCase) {
        this.useCase = useCase;
    }

    // Sin anotación, Spring llena el Request desde los parámetros de consulta (?name=&page=&size=&sort=).
    @GetMapping(path = "/api/v{version}/customers", version = "1")
    public ListCustomersPageResponse list(@Valid ListCustomersRequest request) {
        return ListCustomersWebMapper.toResponse(
            useCase.execute(ListCustomersWebMapper.toQuery(request)));
    }

    // Parámetros de consulta del listado; los que faltan toman su valor por defecto en el WebMapper.
    private record ListCustomersRequest(
        @Size(max = 120, message = "El filtro por nombre admite como máximo 120 caracteres")
        String name,

        @Min(value = 0, message = "La página debe ser 0 o mayor")
        Integer page,

        @Min(value = 1, message = "El tamaño de página debe ser al menos 1")
        @Max(value = 100, message = "El tamaño de página debe ser como máximo 100")
        Integer size,

        @Pattern(regexp = "(id|name),(asc|desc)",
            message = "El orden debe ser id o name, seguido de asc o desc (por ejemplo, name,asc)")
        String sort) {
    }

    private record ListCustomersPageResponse(List<ListCustomersResponse> content, PageMetadata page) {

        public record PageMetadata(int size, int number, long totalElements, int totalPages) {
        }
    }

    private record ListCustomersResponse(Long id, String name, String email, String photoReference) {
    }

    private static final class ListCustomersWebMapper {
        static final int DEFAULT_SIZE = 20;
        static final String DEFAULT_SORT = "name,asc";

        private ListCustomersWebMapper() { }

        static ListCustomersQuery toQuery(ListCustomersRequest request) {
            String[] sort = (request.sort() == null ? DEFAULT_SORT : request.sort()).split(",");
            String name = request.name() == null || request.name().isBlank() ? null : request.name().strip();
            return new ListCustomersQuery(
                name,
                request.page() == null ? 0 : request.page(),
                request.size() == null ? DEFAULT_SIZE : request.size(),
                sort[0],
                "asc".equals(sort[1]));
        }

        static ListCustomersPageResponse toResponse(CustomerPage page) {
            return new ListCustomersPageResponse(
                page.content().stream()
                    .map(c -> new ListCustomersResponse(c.id(), c.name(), c.email(), c.photoReference()))
                    .toList(),
                new ListCustomersPageResponse.PageMetadata(
                    page.size(), page.page(), page.totalElements(), page.totalPages()));
        }
    }
}
