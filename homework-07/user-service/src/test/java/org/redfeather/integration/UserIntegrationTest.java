package org.redfeather.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.redfeather.event.UserEvent;
import org.redfeather.event.UserOperation;
import org.redfeather.kafka.UserEventProducer;
import org.redfeather.model.User;
import org.redfeather.repository.UserRepository;
import org.redfeather.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.hateoas.MediaTypes;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.kafka.admin.auto-create=false"
})
@AutoConfigureMockMvc
@Testcontainers
class UserIntegrationTest {

    @MockitoBean
    private UserEventProducer userEventProducer;

    @Container
    private static final PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17")
                    .withDatabaseName("test_db")
                    .withUsername("test")
                    .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);

        registry.add("spring.jpa.hibernate.ddl-auto",
                () -> "create");
    }

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private UserService userService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final String URL = "/api/users";

    private static final String VALID_JSON = """
            {
                "name": "Alex",
                "email": "alex@example.com",
                "age": 30
            }
            """;

    @BeforeEach
    void setUp() {
        userRepository.deleteAllInBatch();
    }

    @Test
    void shouldCreateUserAndSaveToDatabase() throws Exception {
        MvcResult result = mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Alex"))
                .andExpect(jsonPath("$.email").value("alex@example.com"))
                .andExpect(jsonPath("$.age").value(30))
                .andExpect(jsonPath("$.createdAt").exists())
                .andReturn();

        Long id = objectMapper
                .readTree(result.getResponse().getContentAsString())
                .get("id").asLong();

        User savedUser = userRepository.findById(id).orElseThrow();

        assertThat(savedUser.getName()).isEqualTo("Alex");
        assertThat(savedUser.getEmail()).isEqualTo("alex@example.com");
        assertThat(savedUser.getAge()).isEqualTo(30);
        assertThat(savedUser.getCreatedAt()).isNotNull();
        verify(userEventProducer).send(
                new UserEvent(
                        id,
                        UserOperation.CREATED,
                        "alex@example.com"
                )
        );
    }

    @Test
    void shouldReturnAllUsersFromDatabase() throws Exception {
        userRepository.save(new User(
                "Alex", "alex@example.com", 30));

        userRepository.save(new User(
                "John", "john@example.com", 25));

        mockMvc.perform(get(URL)
                        .accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.users.length()").value(2))
                .andExpect(jsonPath("$._embedded.users[*].email").value(
                        org.hamcrest.Matchers.containsInAnyOrder(
                                "alex@example.com",
                                "john@example.com"
                        )
                ));
    }

    @Test
    void shouldReturnUserById() throws Exception {
        User user = userRepository.save(
                new User("Alex", "alex@example.com", 30));

        mockMvc.perform(get(URL + "/" + user.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.name").value("Alex"))
                .andExpect(jsonPath("$.email").value("alex@example.com"))
                .andExpect(jsonPath("$.age").value(30));
    }

    @Test
    void shouldUpdateUserInDatabase() throws Exception {
        User user = userRepository.save(
                new User("Alex", "alex@example.com", 30));

        Long id = user.getId();

        LocalDateTime createdAt = userRepository.findById(id)
                .orElseThrow()
                .getCreatedAt();

        String json = """
            {
                "name": "Alexander",
                "email": "alexander@example.com",
                "age": 31
            }
            """;

        mockMvc.perform(put(URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Alexander"))
                .andExpect(jsonPath("$.age").value(31));

        User updatedUser = userRepository.findById(id)
                .orElseThrow();

        assertThat(updatedUser.getName()).isEqualTo("Alexander");
        assertThat(updatedUser.getEmail())
                .isEqualTo("alexander@example.com");
        assertThat(updatedUser.getAge()).isEqualTo(31);
        assertThat(updatedUser.getCreatedAt()).isEqualTo(createdAt);

        assertThat(userRepository.count()).isEqualTo(1);
        verifyNoInteractions(userEventProducer);
    }

    @Test
    void shouldDeleteUserFromDatabase() throws Exception {
        User user = userRepository.save(
                new User("Alex", "alex@example.com", 30));

        Long id = user.getId();

        mockMvc.perform(delete(URL + "/" + id))
                .andExpect(status().isNoContent());

        assertThat(userRepository.findById(id)).isEmpty();
        assertThat(userRepository.count()).isZero();

        mockMvc.perform(get(URL + "/" + id))
                .andExpect(status().isNotFound());
        verify(userEventProducer).send(
                new UserEvent(
                        id,
                        UserOperation.DELETED,
                        "alex@example.com"
                )
        );
    }

    @Test
    void shouldRejectDuplicateEmail() throws Exception {
        userRepository.save(
                new User("John", "alex@example.com", 25));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value("Email already exists"));

        assertThat(userRepository.count()).isEqualTo(1);
        verifyNoInteractions(userEventProducer);
    }

    @Test
    void shouldRejectUpdateWithDuplicateEmail() throws Exception {
        User first = userRepository.save(
                new User("Alex", "alex@example.com", 30));

        userRepository.save(
                new User("John", "john@example.com", 25));

        String json = """
            {
                "name": "Alexander",
                "email": "john@example.com",
                "age": 31
            }
            """;

        mockMvc.perform(put(URL + "/" + first.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict());

        User unchangedUser = userRepository
                .findById(first.getId())
                .orElseThrow();

        assertThat(unchangedUser.getName()).isEqualTo("Alex");
        assertThat(unchangedUser.getEmail())
                .isEqualTo("alex@example.com");
        assertThat(unchangedUser.getAge()).isEqualTo(30);
        assertThat(userRepository.count()).isEqualTo(2);
        verifyNoInteractions(userEventProducer);
    }

    @Test
    void shouldNotSaveInvalidUser() throws Exception {
        String json = """
            {
                "name": "Alex",
                "email": "alex@example.com",
                "age": -10
            }
            """;

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        assertThat(userRepository.count()).isZero();
        verifyNoInteractions(userEventProducer);
    }

    @Test
    void shouldFindUsersByDifferentFields() {
        User first = userRepository.save(
                new User("Alex", "alex@example.com", 30));

        User second = userRepository.save(
                new User("Alex", "alex2@example.com", 25));

        userRepository.save(
                new User("John", "john@example.com", 30));

        assertThat(userRepository.findByName("Alex"))
                .extracting(User::getId)
                .containsExactlyInAnyOrder(
                        first.getId(), second.getId());

        assertThat(userRepository.findByAge(30))
                .extracting(User::getEmail)
                .containsExactlyInAnyOrder(
                        "alex@example.com", "john@example.com");

        assertThat(userRepository.findByEmail("alex@example.com"))
                .extracting(User::getId)
                .containsExactly(first.getId());

        assertThat(userRepository.findByName("Unknown"))
                .isEmpty();
    }

    @Test
    void shouldFindUsersWithinDateRange() {
        User first = userRepository.save(
                new User("Alex", "alex@example.com", 30));

        User second = userRepository.save(
                new User("John", "john@example.com", 25));

        User third = userRepository.save(
                new User("Bob", "bob@example.com", 35));

        LocalDateTime from =
                LocalDateTime.of(2026, 1, 1, 0, 0);

        LocalDateTime to = from.plusDays(1);

        jdbcTemplate.update(
                "UPDATE users SET created_at = ? WHERE id = ?",
                from, first.getId());

        jdbcTemplate.update(
                "UPDATE users SET created_at = ? WHERE id = ?",
                to.minusSeconds(1), second.getId());

        jdbcTemplate.update(
                "UPDATE users SET created_at = ? WHERE id = ?",
                to, third.getId());

        assertThat(userRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        from, to))
                .extracting(User::getId)
                .containsExactlyInAnyOrder(
                        first.getId(), second.getId());
    }

    @Test
    void shouldRejectDuplicateEmailAtDatabaseLevel() {
        userRepository.saveAndFlush(
                new User("Alex", "alex@example.com", 30));

        User duplicate =
                new User("John", "alex@example.com", 25);

        assertThatThrownBy(() ->
                userRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    void shouldNotPublishEventWhenTransactionRollsBack() {
        transactionTemplate.executeWithoutResult(status -> {
            userService.createUser(
                    new User(
                            "andrey",
                            "andrey@gmail.com",
                            40));
            verifyNoInteractions(userEventProducer);
            status.setRollbackOnly();
        });

        assertThat(userRepository.count()).isZero();
        verifyNoInteractions(userEventProducer);
    }
}