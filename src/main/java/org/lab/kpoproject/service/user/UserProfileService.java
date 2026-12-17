package org.lab.kpoproject.service.user;

import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.dto.user.ChangePasswordRequest;
import org.lab.kpoproject.dto.user.UpdateUserRequest;
import org.lab.kpoproject.dto.user.UserResponse;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.exception.EmailAlreadyExistsException;
import org.lab.kpoproject.exception.TokenIsntValidException;
import org.lab.kpoproject.mapper.UserMapper;
import org.lab.kpoproject.repository.UserRepository;
import org.lab.kpoproject.utils.redis.RedisUtils;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserRepository rep;
    private final UserMapper mapper;
    private final RedisUtils redisUtils;
    private final PasswordEncoder encoder;

    public UserResponse getProfile(final User user) {
        return mapper.toDto(user);
    }

    @Transactional
    public UserResponse updateProfile(
            final User principal, final UpdateUserRequest request) {
        final User user = findCurrentUserForUpdate(principal);
        final boolean emailChanged =
                !user.getEmail().equals(request.getEmail());
        if (emailChanged && rep.findByEmail(request.getEmail()).isPresent()) {
            throw new EmailAlreadyExistsException();
        }
        mapper.update(request, user);
        if (emailChanged) {
            revokeSession(user);
        }
        return mapper.toDto(user);
    }

    @Transactional
    public void deleteProfile(final User principal) {
        final User user = findCurrentUserForUpdate(principal);
        rep.delete(user);
        rep.flush();
        redisUtils.delete(user.getId(), user.getAuthVersion());
    }

    @Transactional
    public void changePassword(
            final User principal, final ChangePasswordRequest request) {
        final User user = findCurrentUserForUpdate(principal);
        if (!encoder.matches(
                request.getCurrentPassword(), user.getPassword())) {
            throw new BadCredentialsException("Incorrect current password");
        }
        user.setPassword(encoder.encode(request.getNewPassword()));
        revokeSession(user);
    }

    private User findCurrentUserForUpdate(final User principal) {
        return rep.findForUpdate(principal.getId())
                .filter(user -> user.getAuthVersion() ==
                        principal.getAuthVersion())
                .orElseThrow(() -> new TokenIsntValidException(
                        "Token is no longer valid"));
    }

    private void revokeSession(final User user) {
        final long previousVersion = user.getAuthVersion();
        user.invalidateTokens();
        rep.flush();
        redisUtils.delete(user.getId(), previousVersion);
    }
}
