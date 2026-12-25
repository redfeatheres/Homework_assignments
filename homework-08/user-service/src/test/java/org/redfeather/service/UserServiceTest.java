package org.redfeather.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.redfeather.event.UserEvent;
import org.redfeather.event.UserOperation;
import org.redfeather.model.User;
import org.redfeather.repository.UserRepository;
import org.redfeather.service.impl.UserServiceImpl;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private ApplicationEventPublisher applicationEventPublisher;

    @Mock
    private UserRepository userRepository;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserServiceImpl(
                userRepository,
                applicationEventPublisher);
    }

    @Test
    public void shouldCreateUserWhenDataIsValid() {
        User user = new User("Andrey", "andrey@example.com", 30);
        when(userRepository.existsByEmail(user.getEmail())).thenReturn(false);
        when(userRepository.save(user)).thenReturn(user);
        ReflectionTestUtils.setField(user, "id", 1L);

        User result = userService.createUser(user);

        assertSame(user, result);
        verify(userRepository).existsByEmail(user.getEmail());
        verify(userRepository).save(user);
        verify(applicationEventPublisher).publishEvent(
                new UserEvent(
                        1L,
                        UserOperation.CREATED,
                        "andrey@example.com"
                )
        );
    }

    @Test
    public void shouldRejectCreationWhenEmailAlreadyExists() {
        User user = new User("Andrey", "andrey@example.com", 30);
        when(userRepository.existsByEmail(user.getEmail())).thenReturn(true);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> userService.createUser(user)
        );

        assertEquals("Email already exists", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(applicationEventPublisher);
    }

    @Test
    void shouldRejectCreationWhenUserIsNull() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> userService.createUser(null)
        );

        assertEquals("User cannot be null", exception.getMessage());
        verifyNoInteractions(userRepository);
        verifyNoInteractions(applicationEventPublisher);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    public void shouldRejectCreationWhenNameIsBlankOrNull(String name) {
        User user = new User(name, "andrey@example.com", 30);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> userService.createUser(user)
        );

        assertEquals("Name cannot be null or empty", exception.getMessage());
        verifyNoInteractions(userRepository);
        verifyNoInteractions(applicationEventPublisher);
    }

    @Test
    public void shouldNotCallRepositoryWhenNameExceed256Characters() {
        String name = "A".repeat(265);
        User user = new User(name, "andrey@example.com", 30);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> userService.createUser(user)
        );

        assertEquals("Name must not exceed 256 characters.", exception.getMessage());
        verifyNoInteractions(userRepository);
        verifyNoInteractions(applicationEventPublisher);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    public void shouldRejectCreationWhenEmailIsBlankOrNull(String email) {
        User user = new User("Andrey", email, 30);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> userService.createUser(user)
        );

        assertEquals("Email cannot be null or empty", exception.getMessage());
        verifyNoInteractions(userRepository);
        verifyNoInteractions(applicationEventPublisher);
    }

    @Test
    public void shouldCreateUserWhenEmailEquals256Characters() {
        String email = "a".repeat(244) + "@example.com";
        User user = new User("Andrey", email, 30);
        when(userRepository.existsByEmail(user.getEmail())).thenReturn(false);
        when(userRepository.save(user)).thenReturn(user);
        ReflectionTestUtils.setField(user, "id", 1L);

        User result = userService.createUser(user);

        assertSame(user, result);
        verify(userRepository, times(1)).existsByEmail(user.getEmail());
        verify(userRepository, times(1)).save(user);
        verify(applicationEventPublisher).publishEvent(
                new UserEvent(
                        1L,
                        UserOperation.CREATED,
                        email
                )
        );
    }

    @Test
    public void shouldRejectCreationWhenEmailIsTooLong() {
        String email = "a".repeat(245) + "@example.com";
        User user = new User("Andrey", email, 30);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> userService.createUser(user)
        );

        assertEquals("Email must not exceed 256 characters.", exception.getMessage());
        verifyNoInteractions(userRepository);
        verifyNoInteractions(applicationEventPublisher);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "andreyexample.com",
            "andrey@",
            "@example.com",
            "andrey@example",
            "and rey@example.com"
    })
    void shouldRejectCreationWhenEmailFormatIsInvalid(String email) {
        User user = new User("Andrey", email, 30);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> userService.createUser(user)
        );

        assertEquals("Email address is invalid", exception.getMessage());
        verifyNoInteractions(userRepository);
        verifyNoInteractions(applicationEventPublisher);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, -100, Integer.MIN_VALUE})
    void shouldRejectCreationWhenAgeIsInvalid(Integer age) {
        User user = new User("Andrey", "andrey@example.com", age);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> userService.createUser(user)
        );

        assertEquals("Age must be a non-negative integer.", exception.getMessage());
        verifyNoInteractions(userRepository);
        verifyNoInteractions(applicationEventPublisher);
    }

    @Test
    void shouldCreateUserWhenAgeIsZero() {
        User user = new User("Andrey", "andrey@example.com", 0);
        when(userRepository.existsByEmail(user.getEmail())).thenReturn(false);
        when(userRepository.save(user)).thenReturn(user);
        ReflectionTestUtils.setField(user, "id", 1L);

        User result = userService.createUser(user);

        assertSame(user, result);
        verify(userRepository, times(1)).existsByEmail(user.getEmail());
        verify(userRepository, times(1)).save(user);
        verify(applicationEventPublisher).publishEvent(
                new UserEvent(
                        1L,
                        UserOperation.CREATED,
                        "andrey@example.com"
                )
        );
    }

    @Test
    void whenFindUserByExistingIdShouldReturnUser() {
        Long id = 1L;
        User user = new User("Andrey", "andrey@example.com", 30);
        when(userRepository.findById(id)).thenReturn(Optional.of(user));

        User result = userService.getUserById(id);

        assertSame(user, result);
        verify(userRepository, times(1)).findById(id);
    }

    @Test
    void whenFindUserByNotExistingIdShouldReturnNull() {
        Long id = 1L;
        when(userRepository.findById(id)).thenReturn(Optional.empty());

        User result = userService.getUserById(id);

        assertNull(result);
        verify(userRepository, times(1)).findById(id);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {-1L, -100L, 0})
    void whenFindByInvalidIdShouldThrowException(Long id) {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> userService.getUserById(id)
        );

        assertEquals("ID must be a positive number.", exception.getMessage());
        verifyNoInteractions(userRepository);
    }

    @Test
    void whenGetAllUsersShouldReturnAllUsers() {
        User user = new User("Andrey", "andrey@example.com", 0);
        User user2 = new User("John", "john@example.com", 20);
        List<User> expected = List.of(user, user2);
        when(userRepository.findAll()).thenReturn(expected);

        List<User> result = userService.getAllUsers();

        assertEquals(expected, result);
        verify(userRepository).findAll();
    }

    @Test
    void whenGetAllUsersShouldReturnEmptyList() {
        when(userRepository.findAll()).thenReturn(Collections.emptyList());

        List<User> result = userService.getAllUsers();

        assertTrue(result.isEmpty());
        verify(userRepository).findAll();
    }

    @Test
    void whenUpdateUserShouldUpdateUser() {
        Long id = 1L;
        User existingUser = new User("Andrey", "andrey@example.com", 30);
        User updatedData = new User("Alex", "alex@example.com", 31);
        when(userRepository.findById(id)).thenReturn(Optional.of(existingUser));
        when(userRepository.existsByEmailAndIdNot(updatedData.getEmail(), id)).thenReturn(false);
        when(userRepository.save(existingUser)).thenReturn(existingUser);

        User result = userService.updateUser(id, updatedData);

        assertSame(existingUser, result);
        assertEquals("Alex", result.getName());
        assertEquals("alex@example.com", result.getEmail());
        assertEquals(31, result.getAge());
        verify(userRepository).findById(id);
        verify(userRepository).existsByEmailAndIdNot(updatedData.getEmail(), id);
        verify(userRepository).save(existingUser);
        verifyNoInteractions(applicationEventPublisher);
    }

    @Test
    void whenUpdateUserByNotExistingIdShouldReturnNull() {
        Long id = 1L;
        User user = new User("Andrey", "andrey@example.com", 30);
        when(userRepository.findById(id)).thenReturn(Optional.empty());

        User result = userService.updateUser(id, user);

        assertNull(result);
        verify(userRepository).findById(id);
        verifyNoMoreInteractions(userRepository);
        verifyNoInteractions(applicationEventPublisher);
    }

    @Test
    void whenUpdateUserWithAlreadyExistingEmailShouldThrowException() {
        Long id = 1L;
        User user = new User("Andrey", "andrey@example.com", 30);
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmailAndIdNot(user.getEmail(), id))
                .thenReturn(true);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> userService.updateUser(id, user)
        );

        assertEquals("Email already exists", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(applicationEventPublisher);
    }

    @Test
    void whenDeleteUserShouldDeleteUser() {
        Long id = 1L;
        User user = new User("Andrey", "andrey@example.com", 30);
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        ReflectionTestUtils.setField(user, "id", id);

        boolean result = userService.deleteUser(id);

        assertTrue(result);
        verify(userRepository).findById(id);
        verify(userRepository).delete(user);
        verify(applicationEventPublisher).publishEvent(
                new UserEvent(
                        1L,
                        UserOperation.DELETED,
                        "andrey@example.com"
                )
        );
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {-1L, -100L, 0})
    void whenDeleteUserWithInvalidIdShouldThrowException(Long id) {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> userService.deleteUser(id)
        );

        assertEquals("ID must be a positive number.", exception.getMessage());
        verifyNoMoreInteractions(userRepository);
        verifyNoInteractions(applicationEventPublisher);
    }

    @Test
    void whenDeleteUserWithNotExistingIdShouldReturnFalse() {
        Long id = 1L;
        when(userRepository.findById(id)).thenReturn(Optional.empty());

        boolean result = userService.deleteUser(id);

        assertFalse(result);
        verify(userRepository).findById(id);
        verify(userRepository, never()).delete(any(User.class));
        verifyNoMoreInteractions(userRepository);
        verifyNoInteractions(applicationEventPublisher);
    }

    @Test
    void whenFindByNameShouldReturnUser() {
        String name = "Andrey";
        User user = new User(name, "andrey@example.com", 30);
        User user2 = new User(name, "andrey2@example.com", 30);
        List<User> expected = List.of(user, user2);
        when(userRepository.findByName(name)).thenReturn(expected);

        List<User> result = userService.findByName(name);

        assertEquals(expected, result);
        verify(userRepository).findByName(name);
    }

    @Test
    void whenFindByNotExistingNameShouldReturnEmptyList() {
        when(userRepository.findByName("test")).thenReturn(Collections.emptyList());

        List<User> result = userService.findByName("test");

        assertEquals(Collections.emptyList(), result);
        verify(userRepository).findByName("test");
    }

    @Test
    void whenFindByEmailShouldReturnUser() {
        String email = "andrey@example.com";
        User user = new User("Andrey", email, 30);
        List<User> expected = List.of(user);
        when(userRepository.findByEmail(email)).thenReturn(expected);

        List<User> result = userService.findByEmail(email);

        assertEquals(expected, result);
        verify(userRepository).findByEmail(email);
    }

    @Test
    void whenFindByNotExistingEmailShouldReturnEmptyList() {
        String email = "missing@example.com";
        when(userRepository.findByEmail(email)).thenReturn(Collections.emptyList());

        List<User> result = userService.findByEmail(email);

        assertTrue(result.isEmpty());
        verify(userRepository).findByEmail(email);
    }

    @Test
    void whenFindByAgeShouldReturnUser() {
        int age = 30;
        User user = new User("Andrey", "andrey@example.com", 30);
        User user2 = new User("Andrey2", "andrey2@example.com", 30);
        List<User> expected = List.of(user, user2);
        when(userRepository.findByAge(age)).thenReturn(expected);

        List<User> result = userService.findByAge(age);

        assertEquals(expected, result);
        verify(userRepository).findByAge(age);
    }

    @Test
    void whenFindByNotExistingAgeShouldReturnEmptyList() {
        when(userRepository.findByAge(30)).thenReturn(Collections.emptyList());

        List<User> result = userService.findByAge(30);

        assertEquals(Collections.emptyList(), result);
        verify(userRepository).findByAge(30);
    }

    @Test
    void whenFindByDateShouldReturnUser() {
        LocalDate date = LocalDate.of(2020, 1, 1);
        LocalDateTime from = LocalDateTime.of(2020, 1, 1, 0, 0);
        LocalDateTime to = LocalDateTime.of(2020, 1, 2, 0, 0);
        User user = new User("Andrey", "andrey@example.com", 30);
        User user2 = new User("Andrey2", "andrey2@example.com", 30);
        List<User> expected = List.of(user, user2);
        when(userRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(from, to)).thenReturn(expected);

        List<User> result = userService.findByCreatedDate(date);

        assertEquals(expected, result);
        verify(userRepository).findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(from, to);
    }

    @Test
    void whenFindByNullDateShouldThrowException() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> userService.findByCreatedDate(null)
        );

        assertEquals("Date must not be null.", exception.getMessage());
        verifyNoMoreInteractions(userRepository);
    }


}
