package org.redfeather.mapper;

import org.redfeather.dto.UserRequest;
import org.redfeather.dto.UserResponse;
import org.redfeather.model.User;

public final class UserMapper {

    private UserMapper() {
    }

    public static User toEntity(UserRequest request) {
        return new User(
                request.name(),
                request.email(),
                request.age()
        );
    }

    public static UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getAge(),
                user.getCreatedAt()
        );
    }
}
