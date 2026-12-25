package org.redfeather.assembler;

import org.redfeather.controller.UserController;
import org.redfeather.dto.UserResponse;
import org.redfeather.mapper.UserMapper;
import org.redfeather.model.User;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Формирует гипермедиа-представления пользователей
 * и добавляет ссылки на связанные операции REST API.
 */
@Component
public class UserModelAssembler implements
        RepresentationModelAssembler<User, EntityModel<UserResponse>> {

    /**
     * Преобразует пользователя в представление
     * с гипермедиа-ссылками.
     *
     * @param user сущность пользователя
     * @return данные пользователя с навигационными ссылками
     */
    @Override
    public EntityModel<UserResponse> toModel(User user) {
        Long id = user.getId();

        return EntityModel.of(
                UserMapper.toResponse(user),

                linkTo(methodOn(UserController.class)
                        .getUserById(id))
                        .withSelfRel(),

                linkTo(methodOn(UserController.class)
                        .getAllUsers())
                        .withRel("users"),

                linkTo(methodOn(UserController.class)
                        .updateUser(id, null))
                        .withRel("update"),

                linkTo(methodOn(UserController.class)
                        .deleteUser(id))
                        .withRel("delete")
        );
    }

    /**
     * Формирует коллекцию представлений пользователей
     * с навигационными ссылками.
     *
     * @param users коллекция пользователей
     * @return коллекция гипермедиа-представлений
     */
    @Override
    public CollectionModel<EntityModel<UserResponse>> toCollectionModel(
            Iterable<? extends User> users
    ) {
        return RepresentationModelAssembler.super
                .toCollectionModel(users)
                .withFallbackType(EntityModel.class, UserResponse.class)
                .add(
                        linkTo(methodOn(UserController.class)
                                .getAllUsers())
                                .withSelfRel(),

                        linkTo(methodOn(UserController.class)
                                .createUser(null))
                                .withRel("create")
                );
    }
}