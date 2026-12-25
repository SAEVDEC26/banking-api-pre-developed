package gt.edu.cunoc.banking.accounts.usecases.statement.http;

import gt.edu.cunoc.banking.accounts.core.readmodel.StatementLine;
import gt.edu.cunoc.banking.accounts.domain.MovementType;
import gt.edu.cunoc.banking.accounts.domain.OperationType;
import gt.edu.cunoc.banking.accounts.usecases.statement.core.AccountStatementResult;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;

// Presenta el resultado del caso de uso como PDF. Es otra representación del mismo recurso (como el JSON),
// por eso vive en la capa http del slice y el caso de uso no cambia.
final class AccountStatementPdfRenderer {

    private static final ZoneId BANK_ZONE = ZoneId.of("America/Guatemala");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
    private static final Font HEADER = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
    private static final Font BODY = FontFactory.getFont(FontFactory.HELVETICA, 10);

    private AccountStatementPdfRenderer() { }

    static byte[] render(AccountStatementResult statement) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.LETTER, 48, 48, 48, 48);
        PdfWriter.getInstance(document, out);
        document.open();
        document.addTitle("Estado de cuenta " + statement.accountId());

        document.add(new Paragraph("Estado de cuenta", TITLE));
        Paragraph period = new Paragraph("Cuenta " + statement.accountId() + " · del " + statement.from()
            + " al " + statement.to(), BODY);
        period.setSpacingAfter(12);
        document.add(period);

        if (statement.lines().isEmpty()) {
            document.add(new Paragraph("Sin movimientos en el período.", BODY));
        } else {
            document.add(movementsTable(statement));
            document.add(totals(statement));
        }
        document.close();   // escribe el final del archivo; antes de esto el PDF está incompleto
        return out.toByteArray();
    }

    private static PdfPTable movementsTable(AccountStatementResult statement) {
        PdfPTable table = new PdfPTable(new float[] {3, 2, 2, 2, 5});   // anchos relativos de las columnas
        table.setWidthPercentage(100);
        table.setHeaderRows(1);   // el encabezado se repite si la tabla continúa en otra página
        for (String title : new String[] {"Fecha", "Operación", "Tipo", "Monto", "Transferencia"}) {
            table.addCell(cell(title, HEADER, Element.ALIGN_LEFT));
        }
        for (StatementLine line : statement.lines()) {
            table.addCell(cell(line.occurredAt().atZoneSameInstant(BANK_ZONE).format(DATE_TIME), BODY,
                Element.ALIGN_LEFT));
            table.addCell(cell(operationName(line.operation()), BODY, Element.ALIGN_LEFT));
            table.addCell(cell(line.movementType() == MovementType.DEBIT ? "Débito" : "Crédito", BODY,
                Element.ALIGN_LEFT));
            table.addCell(cell(line.amount().toPlainString(), BODY, Element.ALIGN_RIGHT));
            table.addCell(cell(line.transferId() == null ? "" : line.transferId().toString(), BODY, Element.ALIGN_LEFT));
        }
        return table;
    }

    private static String operationName(OperationType operation) {
        return switch (operation) {
            case DEPOSIT -> "Depósito";
            case WITHDRAWAL -> "Retiro";
            case TRANSFER -> "Transferencia";
        };
    }

    private static Paragraph totals(AccountStatementResult statement) {
        BigDecimal debits = sum(statement, MovementType.DEBIT);
        BigDecimal credits = sum(statement, MovementType.CREDIT);
        Paragraph totals = new Paragraph("Débitos: " + debits.toPlainString() + "    Créditos: "
            + credits.toPlainString(), HEADER);
        totals.setSpacingBefore(8);
        return totals;
    }

    private static BigDecimal sum(AccountStatementResult statement, MovementType type) {
        return statement.lines().stream()
            .filter(line -> line.movementType() == type)
            .map(StatementLine::amount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static PdfPCell cell(String text, Font font, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(alignment);
        cell.setPadding(4);
        return cell;
    }
}
