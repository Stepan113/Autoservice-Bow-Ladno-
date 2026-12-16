package org.lab.kpoproject.config;

import jakarta.validation.Validator;
import org.lab.kpoproject.dto.auth.SignUpRequest;
import org.lab.kpoproject.entity.Role;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "bootstrap.admin.enabled", havingValue = "true")
public class AdminBootstrap implements ApplicationRunner {

    private final Logger logger = LoggerFactory.getLogger(AdminBootstrap.class);
    private final UserRepository rep;
    private final PasswordEncoder encoder;
    private final Validator validator;
    private final String email;
    private final String password;
    private final String fio;

    public AdminBootstrap(
            final UserRepository rep,
            final PasswordEncoder encoder,
            final Validator validator,
            @Value("${bootstrap.admin.email}") final String email,
            @Value("${bootstrap.admin.password}") final String password,
            @Value("${bootstrap.admin.fio}") final String fio) {
        this.rep = rep;
        this.encoder = encoder;
        this.validator = validator;
        this.email = email;
        this.password = password;
        this.fio = fio;
    }

    @Override
    @Transactional
    public void run(final ApplicationArguments args) {
        if (rep.existsByRole(Role.ADMIN)) {
            return;
        }
        final SignUpRequest credentials = new SignUpRequest();
        credentials.setEmail(email);
        credentials.setPassword(password);
        credentials.setFio(fio);
        if (!validator.validate(credentials).isEmpty()) {
            throw new IllegalStateException(
                    "Invalid BOOTSTRAP_ADMIN email, password or fio");
        }
        if (rep.findByEmail(email).isPresent()) {
            throw new IllegalStateException(
                    "BOOTSTRAP_ADMIN_EMAIL already belongs to a user");
        }
        final User admin = new User();
        admin.setEmail(email);
        admin.setFio(fio);
        admin.setPassword(encoder.encode(password));
        admin.setRole(Role.ADMIN);
        rep.save(admin);
        logger.info("Initial ADMIN created. " +
                "Disable BOOTSTRAP_ADMIN_ENABLED after this start.");
    }
}
