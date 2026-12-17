package org.lab.kpoproject.service.report;

import org.jspecify.annotations.Nullable;
import org.lab.kpoproject.dto.report.OrdersReportRow;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class OrdersReportCsv {

    public static final String FILE_NAME = "orders-report.csv";
    public static final String CONTENT_TYPE = "text/csv; charset=UTF-8";
    private static final String HEADER =
            "id,createdAt,updatedAt,status,vehicle,ownerFio\r\n";
    private static final Pattern FORMULA_PREFIX = Pattern.compile(
            "[\\t\\r\\n]|" +
                    "[\\p{javaWhitespace}\\p{Zs}\\uFEFF]*[=+@＝＋－＠-]");

    public byte[] write(final List<OrdersReportRow> rows) {
        final var csv = new StringBuilder(HEADER);
        for (final OrdersReportRow row : rows) {
            csv.append(String.join(",",
                    quote(row.id()),
                    quote(row.createdAt().toString()),
                    quote(row.updatedAt().toString()),
                    quote(row.status().name()),
                    quote(row.vehicle()),
                    quote(row.ownerFio())))
                    .append("\r\n");
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String quote(final @Nullable String value) {
        if (value == null) {
            return "\"\"";
        }
        final String prefix = FORMULA_PREFIX.matcher(value).lookingAt() ?
                "'" : "";
        return "\"" + prefix + value.replace("\"", "\"\"") + "\"";
    }
}
