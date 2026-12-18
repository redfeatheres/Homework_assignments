package org.redfeather.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.redfeather.assembler.UserModelAssembler;
import org.redfeather.model.User;
import org.redfeather.repository.UserRepository;
import org.redfeather.service.impl.UserServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.config.EnableHypermediaSupport;
import org.springframework.hateoas.config.EnableHypermediaSupport.HypermediaType;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.AbstractJackson2HttpMessageConverter;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import({
        UserServiceImpl.class,
        UserModelAssembler.class
})
@EnableHypermediaSupport(type = HypermediaType.HAL)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private ApplicationEventPublisher applicationEventPublisher;

    private static final String URL = "/api/users";

    private static final String VALID_JSON = """
            {
                "name": "Alex",
                "email": "alex@example.com",
                "age": 30
            }
            """;

    private User createTestUser() {
        User user = new User("Alex", "alex@example.com", 30);

        ReflectionTestUtils.setField(user, "id", 1L);
        ReflectionTestUtils.setField(user, "createdAt",
                LocalDateTime.of(2026, 1, 1, 12, 0));

        return user;
    }

    @Test
    void shouldReturnAllUsers() throws Exception {
        User user = createTestUser();
        when(userRepository.findAll()).thenReturn(List.of(user));

        mockMvc.perform(get(URL)
                        .accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaTypes.HAL_JSON))
                .andExpect(jsonPath("$._embedded.users.length()")
                        .value(1))
                .andExpect(jsonPath("$._embedded.users[0].id")
                        .value(1))
                .andExpect(jsonPath("$._embedded.users[0].name")
                        .value("Alex"))
                .andExpect(jsonPath("$._embedded.users[0].email")
                        .value("alex@example.com"))
                .andExpect(jsonPath("$._embedded.users[0].age")
                        .value(30))
                .andExpect(jsonPath("$._embedded.users[0].createdAt")
                        .exists())
                .andExpect(jsonPath("$._embedded.users[0]._links.self.href")
                        .value("http://localhost/api/users/1"))
                .andExpect(jsonPath("$._links.self.href")
                        .value("http://localhost/api/users"))
                .andExpect(jsonPath("$._links.create.href")
                        .value("http://localhost/api/users"));

        verify(userRepository).findAll();
    }

    @Test
    void shouldReturnEmptyList() throws Exception {
        when(userRepository.findAll()).thenReturn(List.of());

        mockMvc.perform(get(URL)
                        .accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaTypes.HAL_JSON))
                .andExpect(jsonPath("$._embedded.users[*]")
                        .doesNotExist())
                .andExpect(jsonPath("$._links.self.href")
                        .value("http://localhost/api/users"))
                .andExpect(jsonPath("$._links.create.href")
                        .value("http://localhost/api/users"));

        verify(userRepository).findAll();
    }

    @Test
    void shouldReturnUserById() throws Exception {
        User user = createTestUser();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        mockMvc.perform(get(URL + "/1")
                        .accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaTypes.HAL_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Alex"))
                .andExpect(jsonPath("$.email")
                        .value("alex@example.com"))
                .andExpect(jsonPath("$._links.self.href")
                        .value("http://localhost/api/users/1"))
                .andExpect(jsonPath("$._links.users.href")
                        .value("http://localhost/api/users"))
                .andExpect(jsonPath("$._links.update.href")
                        .value("http://localhost/api/users/1"))
                .andExpect(jsonPath("$._links.delete.href")
                        .value("http://localhost/api/users/1"));

        verify(userRepository).findById(1L);
    }

    @Test
    void shouldReturnNotFoundWhenUserDoesNotExist() throws Exception {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        mockMvc.perform(get(URL + "/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("User not found"));

        verify(userRepository).findById(1L);
    }

    @Test
    void shouldCreateUser() throws Exception {
        User user = createTestUser();

        when(userRepository.existsByEmail("alex@example.com"))
                .thenReturn(false);
        when(userRepository.save(any(User.class)))
                .thenReturn(user);

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaTypes.HAL_JSON)
                        .content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaTypes.HAL_JSON))
                .andExpect(header().string(
                        "Location", "http://localhost/api/users/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Alex"))
                .andExpect(jsonPath("$.email")
                        .value("alex@example.com"))
                .andExpect(jsonPath("$.age").value(30))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$._links.self.href")
                        .value("http://localhost/api/users/1"))
                .andExpect(jsonPath("$._links.users.href")
                        .value("http://localhost/api/users"));

        verify(userRepository).existsByEmail("alex@example.com");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void shouldRejectCreationWhenEmailAlreadyExists() throws Exception {
        when(userRepository.existsByEmail("alex@example.com"))
                .thenReturn(true);

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value("Email already exists"));

        verify(userRepository, never()).save(any(User.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            """
                    {"name":"","email":"alex@example.com","age":30}
                    """,
            """
                    {"name":"Alex","email":"incorrect-email","age":30}
                    """,
            """
                    {"name":"Alex","email":"alex@example.com","age":-10}
                    """,
            """
                    {"name":"Alex","email":"alex@example.com"}
                    """
    })
    void shouldRejectInvalidUser(String json) throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldUpdateUser() throws Exception {
        User user = createTestUser();

        String json = """
            {
                "name": "Alexander",
                "email": "alex@example.com",
                "age": 31
            }
            """;

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(userRepository.existsByEmailAndIdNot(
                "alex@example.com", 1L)).thenReturn(false);
        when(userRepository.save(user)).thenReturn(user);

        mockMvc.perform(put(URL + "/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaTypes.HAL_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaTypes.HAL_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Alexander"))
                .andExpect(jsonPath("$.age").value(31))
                .andExpect(jsonPath("$.createdAt")
                        .value("2026-01-01T12:00:00"))
                .andExpect(jsonPath("$._links.self.href")
                        .value("http://localhost/api/users/1"))
                .andExpect(jsonPath("$._links.update.href")
                        .value("http://localhost/api/users/1"))
                .andExpect(jsonPath("$._links.delete.href")
                        .value("http://localhost/api/users/1"));

        verify(userRepository).save(user);
    }

    @Test
    void shouldReturnNotFoundWhenUpdatingMissingUser() throws Exception {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        mockMvc.perform(put(URL + "/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_JSON))
                .andExpect(status().isNotFound());

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldDeleteUser() throws Exception {
        User user = createTestUser();
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        mockMvc.perform(delete(URL + "/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(userRepository).delete(user);
    }

    @Test
    void shouldReturnNotFoundWhenDeletingMissingUser() throws Exception {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        mockMvc.perform(delete(URL + "/1"))
                .andExpect(status().isNotFound());

        verify(userRepository, never()).delete(any(User.class));
    }

    @Test
    void shouldRejectInvalidId() throws Exception {
        mockMvc.perform(get(URL + "/-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("ID must be a positive number."));

        verifyNoInteractions(userRepository);
    }
}
