package org.redfeather.notification.integration;

import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.ServerSetupTest;
import jakarta.mail.internet.MimeMessage;
import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.redfeather.notification.event.UserEvent;
import org.redfeather.notification.event.UserOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class NotificationIntegrationTest {

    private static final String TOPIC = "user-events-test";

    @Container
    private static final KafkaContainer kafka =
            new KafkaContainer("apache/kafka:3.8.0");

    private static final GreenMail greenMail =
            new GreenMail(ServerSetupTest.SMTP.dynamicPort());

    static {
        greenMail.start();
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private KafkaTemplate<String, UserEvent> kafkaTemplate;

    @DynamicPropertySource
    static void configureProperties(
            DynamicPropertyRegistry registry
    ) {
        registry.add(
                "spring.kafka.bootstrap-servers",
                kafka::getBootstrapServers
        );

        registry.add(
                "spring.mail.port",
                () -> greenMail.getSmtp().getPort()
        );
    }

    @TestConfiguration
    static class KafkaTestConfig {

        @Bean
        NewTopic testTopic() {
            return TopicBuilder.name(TOPIC)
                    .partitions(1)
                    .replicas(1)
                    .build();
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        greenMail.purgeEmailFromAllMailboxes();
    }

    @Test
    void shouldSendCreatedNotificationViaRest() throws Exception {
        String json = """
                {
                    "email": "alex@example.com",
                    "operation": "CREATED"
                }
                """;

        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isNoContent());
        MimeMessage[] messages = greenMail.getReceivedMessages();
        assertThat(messages).hasSize(1);
        MimeMessage message = messages[0];

        assertThat(message.getAllRecipients()[0].toString())
                .isEqualTo("alex@example.com");

        assertThat(message.getSubject())
                .isEqualTo("Account CREATED");

        assertThat(message.getContent().toString().strip())
                .isEqualTo(
                        "Hello! Your account was successfully CREATED."
                );
    }

    @Test
    void shouldSendCreatedNotificationViaKafka() throws Exception {
        UserEvent event = new UserEvent(
                1L,
                UserOperation.CREATED,
                "alex@example.com"
        );

        kafkaTemplate.send(
                TOPIC,
                event.userId().toString(),
                event
        ).get(10, TimeUnit.SECONDS);

        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    assertThat(greenMail.getReceivedMessages())
                            .hasSize(1);
                });
    }

    @Test
    void shouldSendDeletedNotificationViaRest() throws Exception {
        String json = """
                {
                    "email": "alex@example.com",
                    "operation": "DELETED"
                }
                """;

        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isNoContent());

        MimeMessage[] messages = greenMail.getReceivedMessages();

        assertThat(messages).hasSize(1);

        MimeMessage message = messages[0];

        assertThat(message.getAllRecipients()[0].toString())
                .isEqualTo("alex@example.com");

        assertThat(message.getSubject())
                .isEqualTo("Account DELETED");

        assertThat(message.getContent().toString().strip())
                .isEqualTo("Hello! Your account was DELETED.");
    }

    @Test
    void shouldSendDeletedNotificationViaKafka() throws Exception {
        UserEvent event = new UserEvent(
                1L,
                UserOperation.DELETED,
                "alex@example.com"
        );

        kafkaTemplate.send(
                TOPIC,
                event.userId().toString(),
                event
        ).get(10, TimeUnit.SECONDS);

        await()
                .atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    assertThat(greenMail.getReceivedMessages())
                            .hasSize(1);
                });

        MimeMessage message = greenMail.getReceivedMessages()[0];

        assertThat(message.getAllRecipients()[0].toString())
                .isEqualTo("alex@example.com");
        assertThat(message.getSubject())
                .isEqualTo("Account DELETED");
        assertThat(message.getContent().toString().strip())
                .isEqualTo("Hello! Your account was DELETED.");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            """
                    {
                        "email": "incorrect-email",
                        "operation": "CREATED"
                    }
                    """,
            """
                    {
                        "email": "",
                        "operation": "CREATED"
                    }
                    """,
            """
                    {
                        "email": "   ",
                        "operation": "CREATED"
                    }
                    """,
            """
                    {
                        "email": null,
                        "operation": "CREATED"
                    }
                    """,
            """
                    {
                        "operation": "CREATED"
                    }
                    """,
            """
                    {
                        "email": "alex@example.com",
                        "operation": null
                    }
                    """,
            """
                    {
                        "email": "alex@example.com"
                    }
                    """,
            """
                    {
                        "email": "alex@example.com",
                        "operation": "UPDATED"
                    }
                    """
    })
    void shouldRejectInvalidNotificationRequest(String json)
            throws Exception {

        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        assertThat(greenMail.getReceivedMessages()).isEmpty();
    }

    @Test
    void shouldReturnValidationErrorMessage() throws Exception {
        String json = """
                {
                    "email": "incorrect-email",
                    "operation": "CREATED"
                }
                """;

        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Validation failed"))
                .andExpect(jsonPath("$.errors[0].field")
                        .value("email"))
                .andExpect(jsonPath("$.errors[0].message")
                        .value("Invalid email address format"));

        assertThat(greenMail.getReceivedMessages()).isEmpty();
    }

    @AfterAll
    static void tearDown() {
        greenMail.stop();
    }
}