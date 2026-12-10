package org.redfeather.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.redfeather.model.User;
import org.redfeather.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.hateoas.MediaTypes;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class UserIntegrationTest {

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
                        .accept(MediaTypes.HAL_JSON)
                        .content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaTypes.HAL_JSON))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Alex"))
                .andExpect(jsonPath("$.email").value("alex@example.com"))
                .andExpect(jsonPath("$.age").value(30))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$._links.self.href").exists())
                .andExpect(jsonPath("$._links.users.href")
                        .value("http://localhost/api/users"))
                .andReturn();

        Long id = objectMapper
                .readTree(result.getResponse().getContentAsString())
                .get("id").asLong();

        User savedUser = userRepository.findById(id).orElseThrow();

        assertThat(savedUser.getName()).isEqualTo("Alex");
        assertThat(savedUser.getEmail()).isEqualTo("alex@example.com");
        assertThat(savedUser.getAge()).isEqualTo(30);
        assertThat(savedUser.getCreatedAt()).isNotNull();

        String expectedUrl = "http://localhost/api/users/" + id;

        assertThat(result.getResponse().getHeader("Location"))
                .isEqualTo(expectedUrl);

        assertThat(objectMapper
                .readTree(result.getResponse().getContentAsString())
                .path("_links")
                .path("self")
                .path("href")
                .asText())
                .isEqualTo(expectedUrl);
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
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaTypes.HAL_JSON))
                .andExpect(jsonPath("$._embedded.users.length()")
                        .value(2))
                .andExpect(jsonPath("$._embedded.users[*].email")
                        .value(containsInAnyOrder(
                                "alex@example.com",
                                "john@example.com"
                        )))
                .andExpect(jsonPath("$._embedded.users[*]._links.self.href")
                        .value(hasSize(2)))
                .andExpect(jsonPath("$._links.self.href")
                        .value("http://localhost/api/users"))
                .andExpect(jsonPath("$._links.create.href")
                        .value("http://localhost/api/users"));
    }

    @Test
    void shouldReturnUserById() throws Exception {
        User user = userRepository.save(
                new User("Alex", "alex@example.com", 30));

        String userUrl = "http://localhost/api/users/" + user.getId();

        mockMvc.perform(get(URL + "/" + user.getId())
                        .accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaTypes.HAL_JSON))
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.name").value("Alex"))
                .andExpect(jsonPath("$.email").value("alex@example.com"))
                .andExpect(jsonPath("$.age").value(30))
                .andExpect(jsonPath("$._links.self.href")
                        .value(userUrl))
                .andExpect(jsonPath("$._links.users.href")
                        .value("http://localhost/api/users"))
                .andExpect(jsonPath("$._links.update.href")
                        .value(userUrl))
                .andExpect(jsonPath("$._links.delete.href")
                        .value(userUrl));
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
                        .accept(MediaTypes.HAL_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaTypes.HAL_JSON))
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Alexander"))
                .andExpect(jsonPath("$.age").value(31))
                .andExpect(jsonPath("$._links.self.href")
                        .value("http://localhost/api/users/" + id))
                .andExpect(jsonPath("$._links.users.href")
                        .value("http://localhost/api/users"));

        User updatedUser = userRepository.findById(id)
                .orElseThrow();

        assertThat(updatedUser.getName()).isEqualTo("Alexander");
        assertThat(updatedUser.getEmail())
                .isEqualTo("alexander@example.com");
        assertThat(updatedUser.getAge()).isEqualTo(31);
        assertThat(updatedUser.getCreatedAt()).isEqualTo(createdAt);

        assertThat(userRepository.count()).isEqualTo(1);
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
    void shouldGenerateOpenApiDocumentation() throws Exception {
        mockMvc.perform(get("/v3/api-docs")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists())
                .andExpect(jsonPath("$.info.title")
                        .value("User Service API"))
                .andExpect(jsonPath("$.paths['/api/users'].get")
                        .exists())
                .andExpect(jsonPath("$.paths['/api/users'].post")
                        .exists())
                .andExpect(jsonPath("$.paths['/api/users/{id}'].get")
                        .exists())
                .andExpect(jsonPath("$.paths['/api/users/{id}'].put")
                        .exists())
                .andExpect(jsonPath("$.paths['/api/users/{id}'].delete")
                        .exists())
                .andExpect(jsonPath(
                        "$.paths['/api/users'].post.responses['201']")
                        .exists())
                .andExpect(jsonPath(
                        "$.paths['/api/users/{id}'].delete.responses['204']")
                        .exists())
                .andExpect(jsonPath(
                        "$.paths['/api/users'].get.responses['200']" +
                                ".content['application/hal+json']")
                        .exists())
                .andExpect(jsonPath(
                        "$.paths['/api/users'].get.responses['200']" +
                                ".content['application/hal+json'].schema"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/users/{id}'].get.responses['200']" +
                                ".content['application/hal+json'].schema"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/users'].post.responses['201']" +
                                ".content['application/hal+json'].schema"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/users/{id}'].put.responses['200']" +
                                ".content['application/hal+json'].schema"
                ).exists())
                .andExpect(jsonPath(
                        "$.components.schemas.EntityModelUserResponse" +
                                ".properties._links"
                ).exists())
                .andExpect(jsonPath(
                        "$.components.schemas.CollectionModelEntityModelUserResponse" +
                                ".properties._embedded.properties.users"
                ).exists());
    }
}