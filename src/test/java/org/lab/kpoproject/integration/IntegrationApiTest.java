package org.lab.kpoproject.integration;

import org.junit.jupiter.api.Tag;
import org.lab.kpoproject.api.ApiTestSupport;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration-test")
abstract class IntegrationApiTest extends ApiTestSupport {
}
