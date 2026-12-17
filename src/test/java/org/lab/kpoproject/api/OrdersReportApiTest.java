package org.lab.kpoproject.api;

import org.junit.jupiter.api.Test;
import org.lab.kpoproject.dto.report.OrdersReportEmail;
import org.lab.kpoproject.entity.RepairRequest;
import org.lab.kpoproject.entity.Role;
import org.lab.kpoproject.repository.RepairRequestRepository;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrdersReportApiTest extends FastApiTest {

    private static final String REPORT = ADMIN + "/reports/orders";
    private static final String FROM = "2021-01-01T00:00:00Z";
    private static final String TO = "2021-02-01T00:00:00Z";

    @Autowired
    private RepairRequestRepository requests;

    @Test
    void downloadsPeriodFromInclusiveToExclusiveInNewestFirstOrder()
            throws Exception {
        final String admin = token(createAccount(Role.ADMIN));
        seed("Included first", FROM);
        seed("Included last", "2021-01-20T00:00:00Z");
        seed("Excluded", TO);

        final var report = mvc.perform(bearer(get(REPORT).param("from", FROM)
                        .param("to", TO), admin))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"orders-report.csv\""))
                .andReturn().getResponse().getContentAsString();
        assertThat(report).contains("Included first", "Included last")
                .doesNotContain("Excluded");
        assertThat(report.indexOf("Included last"))
                .isLessThan(report.indexOf("Included first"));
        final var limited = mvc.perform(bearer(get(REPORT).param("from", FROM)
                        .param("to", TO).param("limit", "1"), admin))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(limited).contains("Included last")
                .doesNotContain("Included first", "Excluded");
    }

    @Test
    void queuesSameCsvBytesAsDownload() throws Exception {
        final String admin = token(createAccount(Role.ADMIN));
        final byte[] csv = mvc.perform(bearer(get(REPORT), admin))
                .andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsByteArray();
        mvc.perform(bearer(json(post(REPORT + "/email"), """
                        {"email":"recipient@example.test"}
                        """), admin))
                .andExpect(status().isAccepted());
        final var message = ArgumentCaptor.forClass(OrdersReportEmail.class);
        verify(publisher).publish(message.capture());
        assertThat(message.getValue().email())
                .isEqualTo("recipient@example.test");
        assertThat(message.getValue().csv()).isEqualTo(csv);
    }

    @Test
    void rejectsBadPeriodLimitEmailAndUserRole() throws Exception {
        final String admin = token(createAccount(Role.ADMIN));
        mvc.perform(bearer(get(REPORT).param("from", FROM), admin))
                .andExpect(status().isBadRequest());
        mvc.perform(bearer(get(REPORT).param("limit", "1001"), admin))
                .andExpect(status().isBadRequest());
        mvc.perform(bearer(json(post(REPORT + "/email"), """
                        {"email":"invalid-address"}
                        """), admin))
                .andExpect(status().isBadRequest());
        mvc.perform(bearer(get(REPORT), token(createAccount(Role.USER))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(publisher);
    }

    private void seed(final String vehicle, final String timestamp) {
        final var request = new RepairRequest();
        request.setVehicle(vehicle);
        request.setDescription("Test report row");
        request.setCreatedAt(Instant.parse(timestamp));
        request.setUpdatedAt(Instant.parse(timestamp));
        requests.save(request);
    }
}
