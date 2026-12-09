package org.lab.kpoproject.service;

import org.lab.kpoproject.dto.UpdateUserRequest;
import org.lab.kpoproject.dto.UserResponse;
import org.lab.kpoproject.dto.auth.SignUpRequest;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.mapper.UserMapper;
import org.lab.kpoproject.repository.UserRepository;
import org.lab.kpoproject.utils.redis.RedisUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class UserManagementService {

    private final UserRepository rep;
    private final UserMapper mapper;
    private final RedisUtils redisUtils;

    public UserManagementService(
            final UserRepository rep,
            final UserMapper mapper,
            final RedisUtils redisUtils) {
        this.rep = rep;
        this.mapper = mapper;
        this.redisUtils = redisUtils;
    }

    @Transactional
    public UserResponse create(final SignUpRequest request) {
        ensureEmailAvailable(request.getEmail(), null);
        final User user = mapper.toEntity(request);
        return mapper.toDto(rep.save(user));
    }

    public List<UserResponse> getAll() {
        return rep.findAll().stream()
                .map(mapper::toDto)
                .toList();
    }

    public UserResponse getById(final String id) {
        return mapper.toDto(findUser(id));
    }

    @Transactional
    public UserResponse update(
            final String id,
            final UpdateUserRequest request) {
        final User user = findUser(id);
        ensureEmailAvailable(request.getEmail(), id);
        final String oldEmail = user.getEmail();
        mapper.update(request, user);
        final User savedUser = rep.save(user);
        if (!oldEmail.equals(savedUser.getEmail())) {
            redisUtils.delete(oldEmail);
        }
        return mapper.toDto(savedUser);
    }

    @Transactional
    public void delete(final String id) {
        final User user = findUser(id);
        rep.delete(user);
        redisUtils.delete(user.getEmail());
    }

    private User findUser(final String id) {
        return rep.findById(id).orElseThrow(() ->
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Пользователь не найден"));
    }

    private void ensureEmailAvailable(
            final String email,
            final String userId) {
        rep.findByEmail(email)
                .filter(user -> !user.getId().equals(userId))
                .ifPresent(user -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Пользователь с такой почтой уже есть!");
                });
    }
}
