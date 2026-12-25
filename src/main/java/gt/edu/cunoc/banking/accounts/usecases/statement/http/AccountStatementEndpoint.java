package gt.edu.cunoc.banking.accounts.usecases.statement.http;

import gt.edu.cunoc.banking.accounts.domain.MovementType;
import gt.edu.cunoc.banking.accounts.domain.OperationType;
import gt.edu.cunoc.banking.accounts.usecases.statement.core.AccountStatementQuery;
import gt.edu.cunoc.banking.accounts.usecases.statement.core.AccountStatementResult;
import gt.edu.cunoc.banking.accounts.usecases.statement.core.AccountStatementUseCase;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AccountStatementEndpoint {

    private final AccountStatementUseCase useCase;

    AccountStatementEndpoint(AccountStatementUseCase useCase) {
        this.useCase = useCase;
    }

    // Misma ruta, dos representaciones: el cliente elige con la cabecera Accept (negociación de contenido).
    // Sin Accept o con application/json: JSON.
    @GetMapping(path = "/api/v{version}/accounts/{id}/statement", version = "1",
        produces = MediaType.APPLICATION_JSON_VALUE)
    public AccountStatementResponse statement(
            @PathVariable("id") @Positive(message = "El identificador debe ser positivo") Long id,
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return AccountStatementWebMapper.toResponse(
            useCase.execute(AccountStatementWebMapper.toQuery(id, from, to)));
    }

    // Accept: application/pdf. El mismo caso de uso; solo cambia cómo se presenta el resultado.
    @GetMapping(path = "/api/v{version}/accounts/{id}/statement", version = "1",
        produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> statementPdf(
            @PathVariable("id") @Positive(message = "El identificador debe ser positivo") Long id,
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        byte[] pdf = AccountStatementPdfRenderer.render(
            useCase.execute(AccountStatementWebMapper.toQuery(id, from, to)));
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                .filename("estado-de-cuenta-" + id + "-" + from + "-" + to + ".pdf").build().toString())
            .body(pdf);
    }

    private record AccountStatementResponse(Long accountId, LocalDate from, LocalDate to, List<Line> lines) {

        public record Line(OffsetDateTime occurredAt, MovementType type, OperationType operation,
                BigDecimal amount, BigDecimal balanceAfter, UUID transferId) {
        }
    }

    private static final class AccountStatementWebMapper {

        private AccountStatementWebMapper() { }

        static AccountStatementQuery toQuery(Long id, LocalDate from, LocalDate to) {
            return new AccountStatementQuery(id, from, to);
        }

        static AccountStatementResponse toResponse(AccountStatementResult result) {
            return new AccountStatementResponse(result.accountId(), result.from(), result.to(),
                result.lines().stream()
                    .map(line -> new AccountStatementResponse.Line(line.occurredAt(), line.movementType(),
                        line.operation(), line.amount(), line.balanceAfter(), line.transferId()))
                    .toList());
        }
    }
}
