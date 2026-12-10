package org.redfeather.mapper;

import org.redfeather.dto.UserRequest;
import org.redfeather.dto.UserResponse;
import org.redfeather.model.User;

/**
 * Утилитарный класс для преобразования данных
 * между сущностью пользователя и DTO.
 */
public final class UserMapper {

    private UserMapper() {
    }

    /**
     * Преобразует данные запроса в сущность пользователя.
     *
     * @param request данные пользователя из HTTP-запроса
     * @return сущность пользователя
     */
    public static User toEntity(UserRequest request) {
        return new User(
                request.name(),
                request.email(),
                request.age()
        );
    }

    /**
     * Преобразует сущность пользователя в DTO ответа.
     *
     * @param user сущность пользователя
     * @return данные пользователя для HTTP-ответа
     */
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
