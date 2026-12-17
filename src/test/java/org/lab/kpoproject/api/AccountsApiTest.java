package org.lab.kpoproject.api;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.lab.kpoproject.Constant;
import org.lab.kpoproject.entity.Role;
import org.lab.kpoproject.utils.RefreshCookie;
import org.springframework.mail.MailSendException;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountsApiTest extends FastApiTest {

    private static final String PROFILE = Constant.API + "/users/me";
    private static final String CREDENTIALS = """
            {"email":"%s","password":"%s"}
            """;

    @Test
    void registersUserAndRejectsDuplicateEmail() throws Exception {
        final String email = uniqueEmail();
        final String signup = """
                {"email":"%s","password":"%s","fio":"New Customer"}
                """.formatted(email, PASSWORD);
        mvc.perform(json(post("/registration"), signup))
                .andExpect(status().isOk());
        mvc.perform(json(post("/registration"), signup))
                .andExpect(status().isConflict());
        final var account = users.findByEmail(email).orElseThrow();
        assertThat(account.getRole()).isEqualTo(Role.USER);
        assertThat(account.getPassword()).isNotEqualTo(PASSWORD);
        mvc.perform(json(post("/login"),
                        CREDENTIALS.formatted(email, "wrong-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsBlankEmailAndShortPassword() throws Exception {
        mvc.perform(json(post("/registration"), """
                        {"email":" ","password":"short","fio":"Test Customer"}
                        """))
                .andExpect(status().isBadRequest());
        mvc.perform(json(post("/registration"), """
                        {"email":"%s","password":"short","fio":"Test Customer"}
                        """.formatted(uniqueEmail())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void replacesRefreshSessionOnLogin() throws Exception {
        final String email = createAccount(Role.USER).getEmail();
        final Cookie first = login(email).getCookie(RefreshCookie.NAME);
        mvc.perform(post("/reload").cookie(first)).andExpect(status().isOk());
        final Cookie second = login(email).getCookie(RefreshCookie.NAME);
        mvc.perform(post("/reload").cookie(first))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/reload").cookie(second))
                .andExpect(status().isOk());
        mvc.perform(post("/reload")).andExpect(status().isUnauthorized());
    }

    @Test
    void changesProfileEmailAndRevokesOldCredentials() throws Exception {
        final var user = createAccount(Role.USER);
        final var login = login(user.getEmail());
        final String access = login.getContentAsString();
        final String email = uniqueEmail();
        mvc.perform(bearer(get(PROFILE), access))
                .andExpect(jsonPath("$.email").value(user.getEmail()));
        mvc.perform(bearer(json(put(PROFILE), """
                        {"email":"%s","fio":"Updated Customer"}
                        """.formatted(email)), access))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Reauthentication-Required",
                        "true"))
                .andExpect(cookie().maxAge(RefreshCookie.NAME, 0))
                .andExpect(jsonPath("$.email").value(email));
        mvc.perform(bearer(get(PROFILE), access))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/reload").cookie(login.getCookie(RefreshCookie.NAME)))
                .andExpect(status().isUnauthorized());
        mvc.perform(bearer(get(PROFILE), login(email).getContentAsString()))
                .andExpect(jsonPath("$.fio").value("Updated Customer"));
    }

    @Test
    void changesPasswordAndAllowsProfileDeletionWithNewSession()
            throws Exception {
        final String email = createAccount(Role.USER).getEmail();
        final String access = login(email).getContentAsString();
        final String body = """
                {"currentPassword":"%s","newPassword":"NewPassword123!"}
                """;
        mvc.perform(bearer(json(put(PROFILE + "/password"),
                        body.formatted("wrong-password")), access))
                .andExpect(status().isUnauthorized());
        mvc.perform(bearer(json(put(PROFILE + "/password"),
                        body.formatted(PASSWORD)), access))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge(RefreshCookie.NAME, 0));
        mvc.perform(bearer(get(PROFILE), access))
                .andExpect(status().isUnauthorized());
        mvc.perform(json(post("/login"),
                        CREDENTIALS.formatted(email, PASSWORD)))
                .andExpect(status().isUnauthorized());
        final String newAccess = mvc.perform(json(post("/login"),
                        CREDENTIALS.formatted(email, "NewPassword123!")))
                .andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString();
        mvc.perform(bearer(delete(PROFILE), newAccess))
                .andExpect(status().isNoContent());
        assertThat(users.findByEmail(email)).isEmpty();
    }

    @Test
    void restrictsAdminCreationAndRemovesAccountWhenMailFails()
            throws Exception {
        final String email = uniqueEmail();
        final String body = """
                {"email":"%s","fio":"New Admin"}
                """;
        mvc.perform(json(post(ADMIN), body.formatted(email)))
                .andExpect(status().isUnauthorized());
        mvc.perform(bearer(json(post(ADMIN), body.formatted(email)),
                        token(createAccount(Role.USER))))
                .andExpect(status().isForbidden());

        final String admin = token(createAccount(Role.ADMIN));
        mvc.perform(bearer(json(post(ADMIN), body.formatted(email)), admin))
                .andExpect(status().isOk());
        assertThat(users.findByEmail(email).orElseThrow().getRole())
                .isEqualTo(Role.ADMIN);
        verify(emailService).sendNewAdminCredentials(
                eq(email), eq("New Admin"), anyString());

        final String missing = uniqueEmail();
        doThrow(new MailSendException("SMTP unavailable")).when(emailService)
                .sendNewAdminCredentials(eq(missing), anyString(), anyString());
        mvc.perform(bearer(json(post(ADMIN), body.formatted(missing)), admin))
                .andExpect(status().isServiceUnavailable());
        assertThat(users.findByEmail(missing)).isEmpty();
    }

    private MockHttpServletResponse login(final String email) throws Exception {
        return mvc.perform(json(post("/login"),
                        CREDENTIALS.formatted(email, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(cookie().httpOnly(RefreshCookie.NAME, true))
                .andExpect(cookie().path(RefreshCookie.NAME, "/"))
                .andReturn().getResponse();
    }
}
