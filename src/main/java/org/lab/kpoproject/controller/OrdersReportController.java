package org.lab.kpoproject.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.Constant;
import org.lab.kpoproject.dto.report.OrdersReportEmail;
import org.lab.kpoproject.dto.report.OrdersReportEmailInput;
import org.lab.kpoproject.service.notification.NotificationPublisher;
import org.lab.kpoproject.service.report.OrdersReportCsv;
import org.lab.kpoproject.service.report.OrdersReportService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping(Constant.API + "/admin/reports/orders")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class OrdersReportController {

    private final OrdersReportService reports;
    private final OrdersReportCsv csv;
    private final NotificationPublisher publisher;

    @GetMapping
    public ResponseEntity<byte[]> download(
            @RequestParam(name = "from", required = false) final Instant from,
            @RequestParam(name = "to", required = false) final Instant to,
            @RequestParam(name = "limit", defaultValue = "100")
            final int limit) {
        final byte[] report = csv.write(reports.rows(from, to, limit));
        final var disposition = ContentDisposition.attachment()
                .filename(OrdersReportCsv.FILE_NAME)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        OrdersReportCsv.CONTENT_TYPE))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(report);
    }

    @PostMapping("/email")
    public ResponseEntity<Void> send(
            @RequestParam(name = "from", required = false) final Instant from,
            @RequestParam(name = "to", required = false) final Instant to,
            @RequestParam(name = "limit", defaultValue = "100")
            final int limit,
            @Valid @RequestBody final OrdersReportEmailInput input) {
        final byte[] report = csv.write(reports.rows(from, to, limit));
        publisher.publish(new OrdersReportEmail(input.email(), report));
        return ResponseEntity.accepted().build();
    }
}
