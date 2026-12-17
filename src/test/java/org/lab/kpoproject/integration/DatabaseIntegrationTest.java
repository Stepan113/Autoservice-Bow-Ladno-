package org.lab.kpoproject.integration;

import org.junit.jupiter.api.Test;
import org.lab.kpoproject.entity.Part;
import org.lab.kpoproject.entity.Role;
import org.lab.kpoproject.repository.PartRepository;
import org.lab.kpoproject.utils.RefreshCookie;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DatabaseIntegrationTest extends IntegrationApiTest {

    @Autowired
    private PartRepository parts;

    @Test
    void replacesRefreshTokenInRedisAndUsesNewToken() throws Exception {
        final String email = createAccount(Role.USER).getEmail();
        final String credentials = """
                {"email":"%s","password":"%s"}
                """.formatted(email, PASSWORD);
        final var first = mvc.perform(json(post("/login"), credentials))
                .andExpect(status().isOk()).andReturn().getResponse()
                .getCookie(RefreshCookie.NAME);
        mvc.perform(post("/reload").cookie(first)).andExpect(status().isOk());
        final var second = mvc.perform(json(post("/login"), credentials))
                .andExpect(status().isOk()).andReturn().getResponse()
                .getCookie(RefreshCookie.NAME);

        mvc.perform(post("/reload").cookie(first))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/reload").cookie(second)).andExpect(status().isOk());
    }

    @Test
    void postgresAllowsOnlyOneRequestToReserveTheLastPart() throws Exception {
        final Part part = new Part();
        part.setSku(UUID.randomUUID().toString());
        part.setName("Last available filter");
        part.setQuantity(1);
        final String partId = parts.save(part).getId();
        final String owner = token(createAccount(Role.USER));
        final String admin = token(createAccount(Role.ADMIN));
        final String first = createRepair(owner);
        final String second = createRepair(owner);
        final String assignment = """
                {"works":[{"workCode":"OIL_CHANGE",
                           "parts":[{"partId":"%s","quantity":1}]}]}
                """.formatted(partId);
        final var ready = new CountDownLatch(2);
        final var start = new CountDownLatch(1);
        final var executor = Executors.newFixedThreadPool(2);
        try {
            final var one = executor.submit(() ->
                    reserve(first, assignment, admin, ready, start));
            final var two = executor.submit(() ->
                    reserve(second, assignment, admin, ready, start));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            assertThat(new int[]{one.get(15, TimeUnit.SECONDS),
                two.get(15, TimeUnit.SECONDS)})
                    .containsExactlyInAnyOrder(200, 409);
            assertThat(parts.findById(partId).orElseThrow().getQuantity())
                    .isZero();
        } finally {
            executor.shutdownNow();
        }
    }

    private int reserve(
            final String id, final String input, final String admin,
            final CountDownLatch ready, final CountDownLatch start)
            throws Exception {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Reservation did not start");
        }
        return mvc.perform(bearer(json(put(
                        ADMIN_REQUESTS + "/{id}/assignments", id), input),
                        admin))
                .andReturn().getResponse().getStatus();
    }
}
