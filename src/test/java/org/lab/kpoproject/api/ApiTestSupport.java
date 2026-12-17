package org.lab.kpoproject.api;

import com.jayway.jsonpath.JsonPath;
import org.lab.kpoproject.Constant;
import org.lab.kpoproject.entity.Role;
import org.lab.kpoproject.entity.TypeToken;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.repository.UserRepository;
import org.lab.kpoproject.utils.jwt.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public abstract class ApiTestSupport {

    protected static final String REQUESTS = Constant.API + "/repair-requests";
    protected static final String ADMIN = Constant.API + "/admin";
    protected static final String ADMIN_REQUESTS = ADMIN + "/repair-requests";
    protected static final String REPAIR = """
            {"vehicle":"Lada Vesta","description":"Brakes need inspection"}
            """;
    protected static final String PASSWORD = "TestPassword123!";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected UserRepository users;

    @Autowired
    private PasswordEncoder passwords;

    @Autowired
    private JwtUtils tokens;

    protected User createAccount(final Role role) {
        final User user = new User();
        user.setEmail(uniqueEmail());
        user.setFio("Test Customer");
        user.setRole(role);
        user.setPassword(passwords.encode(PASSWORD));
        return users.save(user);
    }

    protected String token(final User user) {
        return tokens.generateToken(user, TypeToken.ACCESS);
    }

    protected String uniqueEmail() {
        return UUID.randomUUID() + "@example.test";
    }

    protected MockHttpServletRequestBuilder json(
            final MockHttpServletRequestBuilder request, final String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    protected MockHttpServletRequestBuilder bearer(
            final MockHttpServletRequestBuilder request, final String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    protected String createRepair(final String token) throws Exception {
        final var response = mvc.perform(bearer(
                        json(post(REQUESTS), REPAIR), token))
                .andExpect(status().isCreated())
                .andReturn().getResponse();
        return JsonPath.read(response.getContentAsString(), "$.id");
    }
}
