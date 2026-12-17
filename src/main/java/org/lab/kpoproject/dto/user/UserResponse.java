package org.lab.kpoproject.dto.user;

import org.lab.kpoproject.entity.User;

public record UserResponse(String id, String fio, String email) {

    public static UserResponse from(final User user) {
        return new UserResponse(user.getId(), user.getFio(), user.getEmail());
    }
}
