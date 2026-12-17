package org.lab.kpoproject.unit;

import org.junit.jupiter.api.Test;
import org.lab.kpoproject.dto.report.OrdersReportRow;
import org.lab.kpoproject.entity.RepairRequestStatus;
import org.lab.kpoproject.service.report.OrdersReportCsv;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OrdersReportCsvTest {

    private static final String HEADER =
            "id,createdAt,updatedAt,status,vehicle,ownerFio\r\n";
    private static final Instant TIMESTAMP =
            Instant.parse("2026-01-11T00:00:00Z");

    private final OrdersReportCsv csv = new OrdersReportCsv();

    @Test
    void emptyResultContainsOnlyHeaders() {
        assertThat(new String(csv.write(List.of()), StandardCharsets.UTF_8))
                .isEqualTo(HEADER);
    }

    @Test
    void escapesQuotesAndLineBreaksAndWritesEmptyOwner() {
        final var row = new OrdersReportRow("id", TIMESTAMP, TIMESTAMP,
                RepairRequestStatus.NEW, "Лада, \"Нива\"\n4×4", null);

        assertThat(new String(csv.write(List.of(row)), StandardCharsets.UTF_8))
                .startsWith(HEADER)
                .endsWith(",\"NEW\",\"Лада, \"\"Нива\"\"\n4×4\",\"\"\r\n");
    }

    @Test
    void preventsSpreadsheetFormulaEvaluationInTextCells() {
        final var row = new OrdersReportRow("id", TIMESTAMP, TIMESTAMP,
                RepairRequestStatus.COMPLETED, " =1+1", "\t+123");

        assertThat(new String(csv.write(List.of(row)), StandardCharsets.UTF_8))
                .endsWith(",\"COMPLETED\",\"' =1+1\",\"'\t+123\"\r\n");
    }
}
