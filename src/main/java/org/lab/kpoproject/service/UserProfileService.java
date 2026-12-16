package org.lab.kpoproject.service;

import org.lab.kpoproject.dto.UserResponse;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.mapper.UserMapper;
import org.springframework.stereotype.Service;

@Service
public class UserProfileService {

    private final UserMapper mapper;

    public UserProfileService(final UserMapper mapper) {
        this.mapper = mapper;
    }

    public UserResponse getProfile(final User user) {
        return mapper.toDto(user);
    }
}
