
package org.redfeather.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.redfeather.assembler.UserModelAssembler;
import org.redfeather.dto.ErrorResponse;
import org.redfeather.dto.UserRequest;
import org.redfeather.dto.UserResponse;
import org.redfeather.mapper.UserMapper;
import org.redfeather.model.User;
import org.redfeather.service.UserService;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.MediaTypes;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * REST-контроллер для управления пользователями.
 */
@Tag(
        name = "Пользователи",
        description = "Операции создания, получения, " +
                "обновления и удаления пользователей"
)
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final UserModelAssembler userModelAssembler;

    public UserController(
            UserService userService,
            UserModelAssembler userModelAssembler
    ) {
        this.userService = userService;
        this.userModelAssembler = userModelAssembler;
    }

    @Operation(
            summary = "Получение всех пользователей",
            description = "Возвращает список пользователей из базы данных"
    )
    @ApiResponse(
            responseCode = "200",
            description = "Список пользователей с навигационными ссылками",
            useReturnTypeSchema = true
    )
    @GetMapping
    public CollectionModel<EntityModel<UserResponse>> getAllUsers() {
        return userModelAssembler.toCollectionModel(
                userService.getAllUsers()
        );
    }

    /**
     * Возвращает пользователя по его идентификатору.
     *
     * @param id идентификатор пользователя
     * @return данные найденного пользователя
     * @throws ResponseStatusException если пользователь не найден
     */
    @Operation(
            summary = "Получение пользователя по ID",
            description = "Возвращает данные пользователя " +
                    "по указанному идентификатору"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Пользователь найден",
                    useReturnTypeSchema = true
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Некорректный идентификатор пользователя",
                    content = @Content(
                            mediaType = MediaTypes.HAL_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            ),
                            examples = @ExampleObject(
                                    value = """
                                {
                                  "status": 400,
                                  "message": "ID must be a positive number."
                                }
                                """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Пользователь не найден",
                    content = @Content(
                            mediaType = MediaTypes.HAL_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            ),
                            examples = @ExampleObject(
                                    value = """
                                {
                                  "status": 404,
                                  "message": "User not found"
                                }
                                """
                            )
                    )
            )
    })
    @GetMapping("/{id}")
    public EntityModel<UserResponse> getUserById(
            @Parameter(
                    description = "Идентификатор пользователя",
                    example = "1",
                    schema = @Schema(
                            type = "integer",
                            format = "int64",
                            minimum = "1"
                    )
            )
            @PathVariable Long id
    ) {
        User user = userService.getUserById(id);

        if (user == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "User not found");
        }

        return userModelAssembler.toModel(user);
    }

    /**
     * Создаёт нового пользователя.
     *
     * @param request данные нового пользователя
     * @return ответ с созданным пользователем
     * и ссылкой на него в заголовке Location
     */
    @Operation(
            summary = "Создание пользователя",
            description = "Создаёт пользователя и сохраняет его в базе данных"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Пользователь успешно создан",
                    useReturnTypeSchema = true
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Некорректные данные пользователя",
                    content = @Content(
                            mediaType = MediaTypes.HAL_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            ),
                            examples = {
                                    @ExampleObject(
                                            name = "Некорректное имя",
                                            value = """
                                        {
                                          "status": 400,
                                          "message": "Name cannot be null or empty"
                                        }
                                        """
                                    ),
                                    @ExampleObject(
                                            name = "Некорректный email",
                                            value = """
                                        {
                                          "status": 400,
                                          "message": "Email address is invalid"
                                        }
                                        """
                                    ),
                                    @ExampleObject(
                                            name = "Некорректный возраст",
                                            value = """
                                        {
                                          "status": 400,
                                          "message": "Age must be a non-negative integer."
                                        }
                                        """
                                    )
                            }
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Указанный email уже используется",
                    content = @Content(
                            mediaType = MediaTypes.HAL_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            ),
                            examples = @ExampleObject(
                                    value = """
                                {
                                  "status": 409,
                                  "message": "Email already exists"
                                }
                                """
                            )
                    )
            )
    })
    @PostMapping
    public ResponseEntity<EntityModel<UserResponse>> createUser(
            @RequestBody UserRequest request) {

        User user = UserMapper.toEntity(request);
        User createdUser = userService.createUser(user);

        EntityModel<UserResponse> userModel =
                userModelAssembler.toModel(createdUser);

        return ResponseEntity
                .created(userModel
                        .getRequiredLink(IanaLinkRelations.SELF)
                        .toUri())
                .body(userModel);
    }

    /**
     * Обновляет данные существующего пользователя.
     *
     * @param id      идентификатор пользователя
     * @param request новые данные пользователя
     * @return данные обновлённого пользователя
     * @throws ResponseStatusException если пользователь не найден
     */
    @Operation(
            summary = "Обновление пользователя",
            description = "Обновляет данные пользователя " +
                    "по указанному идентификатору"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Пользователь успешно обновлён",
                    useReturnTypeSchema = true
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Некорректные данные или идентификатор пользователя",
                    content = @Content(
                            mediaType = MediaTypes.HAL_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            ),
                            examples = {
                                    @ExampleObject(
                                            name = "Некорректное имя",
                                            value = """
                                        {
                                          "status": 400,
                                          "message": "Name cannot be null or empty"
                                        }
                                        """
                                    ),
                                    @ExampleObject(
                                            name = "Некорректный email",
                                            value = """
                                        {
                                          "status": 400,
                                          "message": "Email address is invalid"
                                        }
                                        """
                                    ),
                                    @ExampleObject(
                                            name = "Некорректный возраст",
                                            value = """
                                        {
                                          "status": 400,
                                          "message": "Age must be a non-negative integer."
                                        }
                                        """
                                    ),
                                    @ExampleObject(
                                            name = "Некорректный ID",
                                            value = """
                                        {
                                          "status": 400,
                                          "message": "ID must be a positive number."
                                        }
                                        """
                                    )
                            }
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Пользователь не найден",
                    content = @Content(
                            mediaType = MediaTypes.HAL_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            ),
                            examples = @ExampleObject(
                                    value = """
                                {
                                  "status": 404,
                                  "message": "User not found"
                                }
                                """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Указанный email уже используется",
                    content = @Content(
                            mediaType = MediaTypes.HAL_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            ),
                            examples = @ExampleObject(
                                    value = """
                                {
                                  "status": 409,
                                  "message": "Email already exists"
                                }
                                """
                            )
                    )
            )
    })
    @PutMapping("/{id}")
    public EntityModel<UserResponse> updateUser(
            @Parameter(
                    description = "Идентификатор пользователя",
                    example = "1",
                    schema = @Schema(
                            type = "integer",
                            format = "int64",
                            minimum = "1"
                    )
            )
            @PathVariable Long id,
            @RequestBody UserRequest request
    ) {
        User user = UserMapper.toEntity(request);
        User updatedUser = userService.updateUser(id, user);

        if (updatedUser == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "User not found");
        }

        return userModelAssembler.toModel(updatedUser);
    }

    /**
     * Удаляет пользователя по его идентификатору.
     *
     * @param id идентификатор пользователя
     * @return ответ без тела со статусом 204 No Content
     * @throws ResponseStatusException если пользователь не найден
     */
    @Operation(
            summary = "Удаление пользователя",
            description = "Удаляет пользователя из базы данных"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "204",
                    description = "Пользователь успешно удалён",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Некорректный идентификатор пользователя",
                    content = @Content(
                            mediaType = MediaTypes.HAL_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            ),
                            examples = @ExampleObject(
                                    value = """
                                {
                                  "status": 400,
                                  "message": "ID must be a positive number."
                                }
                                """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Пользователь не найден",
                    content = @Content(
                            mediaType = MediaTypes.HAL_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            ),
                            examples = @ExampleObject(
                                    value = """
                                {
                                  "status": 404,
                                  "message": "User not found"
                                }
                                """
                            )
                    )
            )
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(
            @Parameter(
                    description = "Идентификатор пользователя",
                    example = "1",
                    schema = @Schema(
                            type = "integer",
                            format = "int64",
                            minimum = "1"
                    )
            )
            @PathVariable Long id

    ) {
        if (!userService.deleteUser(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "User not found");
        }

        return ResponseEntity.noContent().build();
    }
}
