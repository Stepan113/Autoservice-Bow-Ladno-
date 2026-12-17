package org.lab.kpoproject.api;

import org.junit.jupiter.api.Test;
import org.lab.kpoproject.dto.EmailNotification;
import org.lab.kpoproject.entity.Role;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RepairRequestsApiTest extends FastApiTest {

    @Test
    void createsListsUpdatesAndDeletesOnlyOwnRequests() throws Exception {
        final String owner = token(createAccount(Role.USER));
        final String other = token(createAccount(Role.USER));
        final String id = createRepair(owner);

        mvc.perform(bearer(get(REQUESTS + "/{id}", id), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NEW"));
        mvc.perform(bearer(get(REQUESTS), owner))
                .andExpect(jsonPath("$.page.totalElements").value(1));
        mvc.perform(bearer(get(REQUESTS), other))
                .andExpect(jsonPath("$.page.totalElements").value(0));
        mvc.perform(bearer(get(REQUESTS + "/{id}", id), other))
                .andExpect(status().isNotFound());
        mvc.perform(bearer(json(put(REQUESTS + "/{id}", id), REPAIR), other))
                .andExpect(status().isNotFound());
        mvc.perform(bearer(delete(REQUESTS + "/{id}", id), other))
                .andExpect(status().isNotFound());
        mvc.perform(bearer(json(put(REQUESTS + "/{id}", id), """
                        {"vehicle":"Lada Niva","description":"Updated"}
                        """), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicle").value("Lada Niva"))
                .andExpect(jsonPath("$.status").value("NEW"));
        mvc.perform(bearer(delete(REQUESTS + "/{id}", id), owner))
                .andExpect(status().isNoContent());
        mvc.perform(bearer(get(REQUESTS + "/{id}", id), owner))
                .andExpect(status().isNotFound());
    }

    @Test
    void validatesRequestAndPaginationAndRequiresAuthentication()
            throws Exception {
        final String owner = token(createAccount(Role.USER));
        mvc.perform(json(post(REQUESTS), REPAIR))
                .andExpect(status().isUnauthorized());
        mvc.perform(bearer(json(post(REQUESTS), "{}"), owner))
                .andExpect(status().isBadRequest());
        createRepair(owner);
        createRepair(owner);
        mvc.perform(bearer(get(REQUESTS).param("size", "1")
                        .param("page", "1"), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(2))
                .andExpect(jsonPath("$.page.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(1));
        mvc.perform(bearer(get(REQUESTS).param("size", "101"), owner))
                .andExpect(status().isBadRequest());
        mvc.perform(bearer(get(ADMIN_REQUESTS), owner))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminFiltersTransitionsAndNotifiesOnlyOnActualChange()
            throws Exception {
        final var owner = createAccount(Role.USER);
        final String admin = token(createAccount(Role.ADMIN));
        final String id = createRepair(token(owner));
        mvc.perform(bearer(get(ADMIN_REQUESTS + "/{id}", id), admin))
                .andExpect(jsonPath("$.ownerId").value(owner.getId()));
        mvc.perform(bearer(json(put(ADMIN_REQUESTS + "/{id}", id),
                        repairStatus("COMPLETED")), admin))
                .andExpect(status().isConflict());
        mvc.perform(bearer(json(put(ADMIN_REQUESTS + "/{id}", id),
                        repairStatus("IN_PROGRESS")), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        mvc.perform(bearer(json(put(ADMIN_REQUESTS + "/{id}", id),
                        repairStatus("IN_PROGRESS")), admin))
                .andExpect(status().isOk());
        mvc.perform(bearer(get(ADMIN_REQUESTS).param("ownerId", owner.getId())
                        .param("status", "IN_PROGRESS"), admin))
                .andExpect(jsonPath("$.content[0].id").value(id))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        final var notification =
                ArgumentCaptor.forClass(EmailNotification.class);
        verify(publisher).publish(notification.capture());
        verifyNoMoreInteractions(publisher);
        assertThat(notification.getValue().recipients())
                .containsExactly(owner.getEmail());
        assertThat(notification.getValue().body()).contains(id, "В работе");

        mvc.perform(bearer(delete(ADMIN_REQUESTS + "/{id}", id), admin))
                .andExpect(status().isNoContent());
    }

    private String repairStatus(final String status) {
        return """
                {"vehicle":"Lada Vesta","description":"Checked","status":"%s"}
                """.formatted(status);
    }
}
