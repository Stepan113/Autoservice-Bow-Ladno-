package org.lab.kpoproject.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lab.kpoproject.entity.Part;
import org.lab.kpoproject.entity.Role;
import org.lab.kpoproject.repository.PartRepository;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WarehouseApiTest extends FastApiTest {

    private static final String STOCK = ADMIN + "/parts";
    private static final String PURCHASES = ADMIN + "/purchase-requests";
    private static final String WORK_TYPES = ADMIN + "/work-types";
    private static final String REPAIR_STATUS = """
            {"vehicle":"Lada Vesta","description":"Brakes","status":"%s"}
            """;

    @Autowired
    private PartRepository parts;

    private String admin;

    @BeforeEach
    void signInAdmin() {
        admin = token(createAccount(Role.ADMIN));
    }

    @Test
    void validatesPurchaseItemsAndKeepsStockUnchanged() throws Exception {
        final String partId = seedPart(0);
        final var response = mvc.perform(bearer(json(post(PURCHASES), """
                        {"items":[{"partId":"%s","quantity":4}]}
                        """.formatted(partId)), admin))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].quantity").value(4))
                .andReturn().getResponse();
        final String id = JsonPath.read(response.getContentAsString(), "$.id");
        mvc.perform(bearer(get(PURCHASES + "/{id}", id), admin))
                .andExpect(jsonPath("$.items[0].partId").value(partId));
        mvc.perform(bearer(get(STOCK).param("size", "1"), admin))
                .andExpect(jsonPath("$.content.length()").value(1));
        assertQuantity(partId, 0);
        mvc.perform(bearer(json(post(PURCHASES), """
                        {"items":[{"partId":"%s","quantity":1.5}]}
                        """.formatted(partId)), admin))
                .andExpect(status().isBadRequest());
        mvc.perform(bearer(json(post(PURCHASES), """
                        {"items":[{"partId":"%1$s","quantity":1},
                                  {"partId":"%1$s","quantity":2}]}
                        """.formatted(partId)), admin))
                .andExpect(status().isBadRequest());
        mvc.perform(bearer(json(post(PURCHASES), """
                        {"items":[{"partId":"missing","quantity":2}]}
                        """), admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void replacesManualAssignmentsAndRollsBackWhenStockIsInsufficient()
            throws Exception {
        final String id = createRepair(token(createAccount(Role.USER)));
        final String partId = seedPart(5);
        final String path = ADMIN_REQUESTS + "/" + id + "/assignments";
        final String body = """
                {"works":[{"workCode":"OIL_CHANGE",
                           "parts":[{"partId":"%s","quantity":%d}]}]}
                """;
        for (final int count : new int[]{3, 3, 1}) {
            mvc.perform(bearer(json(put(path), body.formatted(partId, count)),
                            admin))
                    .andExpect(status().isOk());
            assertQuantity(partId, 5 - count);
        }
        mvc.perform(bearer(json(put(path), body.formatted(partId, 6)), admin))
                .andExpect(status().isConflict());
        assertQuantity(partId, 4);
        mvc.perform(bearer(get(path), admin))
                .andExpect(jsonPath("$.works[0].parts[0].quantity").value(1));
        mvc.perform(bearer(json(put(ADMIN_REQUESTS + "/{id}", id),
                        REPAIR_STATUS.formatted("CANCELLED")), admin))
                .andExpect(status().isOk());
        assertQuantity(partId, 5);
        mvc.perform(bearer(get(path), admin))
                .andExpect(jsonPath("$.works[0].parts").isEmpty());
    }

    @Test
    void assignsConfiguredPartsAndRetainsConsumedStock() throws Exception {
        final String id = createRepair(token(createAccount(Role.USER)));
        final String partId = seedPart(5);
        final String path = ADMIN_REQUESTS + "/" + id +
                "/assignments/automatic";
        mvc.perform(bearer(get(WORK_TYPES), admin))
                .andExpect(jsonPath("$[0].code").isNotEmpty());
        mvc.perform(bearer(json(put(WORK_TYPES + "/OIL_CHANGE/parts"), """
                        {"parts":[{"partId":"%s","quantity":2}]}
                        """.formatted(partId)), admin))
                .andExpect(jsonPath("$.configured").value(true));
        mvc.perform(bearer(get(WORK_TYPES + "/OIL_CHANGE/parts"), admin))
                .andExpect(jsonPath("$.parts[0].partId").value(partId));
        mvc.perform(bearer(json(put(path), """
                        {"workCodes":["OIL_CHANGE","OIL_CHANGE"]}
                        """), admin))
                .andExpect(status().isBadRequest());
        mvc.perform(bearer(json(put(path), """
                        {"workCodes":["OIL_CHANGE"]}
                        """), admin))
                .andExpect(jsonPath("$.works[0].parts[0].quantity").value(2));
        assertQuantity(partId, 3);
        mvc.perform(bearer(json(put(ADMIN_REQUESTS + "/{id}", id),
                        REPAIR_STATUS.formatted("IN_PROGRESS")), admin))
                .andExpect(status().isOk());
        mvc.perform(bearer(json(put(ADMIN_REQUESTS + "/{id}", id),
                        REPAIR_STATUS.formatted("COMPLETED")), admin))
                .andExpect(status().isOk());
        mvc.perform(bearer(delete(ADMIN_REQUESTS + "/{id}", id), admin))
                .andExpect(status().isNoContent());
        assertQuantity(partId, 3);
    }

    private String seedPart(final int quantity) {
        final Part part = new Part();
        part.setSku(UUID.randomUUID().toString());
        part.setName("Oil filter");
        part.setQuantity(quantity);
        return parts.save(part).getId();
    }

    private void assertQuantity(final String partId, final int quantity)
            throws Exception {
        mvc.perform(bearer(get(STOCK + "/{id}", partId), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(quantity));
    }
}
