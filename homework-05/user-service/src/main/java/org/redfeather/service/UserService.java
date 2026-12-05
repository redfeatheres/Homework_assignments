
package org.redfeather.service;

import org.redfeather.event.UserEvent;
import org.redfeather.event.UserOperation;
import org.redfeather.exception.EmailAlreadyExistsException;
import org.redfeather.model.User;
import org.redfeather.repository.UserRepository;
import org.redfeather.validation.UserValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class UserService {

    private static final Logger log =
            LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final ApplicationEventPublisher applicationEventPublisher;

    public UserService(UserRepository userRepository,
                       ApplicationEventPublisher applicationEventPublisher
    ) {
        this.userRepository = userRepository;
        this.applicationEventPublisher = applicationEventPublisher;
    }

    @Transactional
    public User createUser(User user) {
        UserValidator.validateUser(user);

        if (userRepository.existsByEmail(user.getEmail())) {
            throw new EmailAlreadyExistsException("Email already exists");
        }

        User createdUser = userRepository.save(user);
        applicationEventPublisher.publishEvent(
                new UserEvent(
                        createdUser.getId(),
                        UserOperation.CREATED,
                        createdUser.getEmail())
        );
        log.info("User created. ID: {}", createdUser.getId());

        return createdUser;
    }

    public User getUserById(Long id) {
        UserValidator.validateId(id);

        return userRepository.findById(id).orElse(null);
    }

    public List<User> findByName(String name) {
        UserValidator.validateName(name);

        return userRepository.findByName(name);
    }

    public List<User> findByAge(Integer age) {
        UserValidator.validateAge(age);

        return userRepository.findByAge(age);
    }

    public List<User> findByEmail(String email) {
        UserValidator.validateEmail(email);

        return userRepository.findByEmail(email);
    }

    public List<User> findByCreatedDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("Date must not be null.");
        }

        LocalDateTime from = date.atStartOfDay();
        LocalDateTime to = date.plusDays(1).atStartOfDay();

        return userRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        from, to);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @Transactional
    public User updateUser(Long id, User user) {
        UserValidator.validateUser(user);
        UserValidator.validateId(id);

        User existingUser = userRepository
                .findById(id)
                .orElse(null);

        if (existingUser == null) {
            log.info("Update skipped: user not found. ID: {}", id);
            return null;
        }

        if (userRepository.existsByEmailAndIdNot(user.getEmail(), id)) {
            throw new EmailAlreadyExistsException("Email already exists");
        }

        existingUser.setName(user.getName());
        existingUser.setEmail(user.getEmail());
        existingUser.setAge(user.getAge());

        User updatedUser = userRepository.save(existingUser);

        log.info("User updated. ID: {}", id);

        return updatedUser;
    }

    @Transactional
    public boolean deleteUser(Long id) {
        UserValidator.validateId(id);

        User user = userRepository.findById(id).orElse(null);

        if (user == null) {
            log.info("Delete skipped: user not found. ID: {}", id);
            return false;
        }

        userRepository.delete(user);
        applicationEventPublisher.publishEvent(
                new UserEvent(
                        user.getId(),
                        UserOperation.DELETED,
                        user.getEmail())
        );
        log.info("User deleted. ID: {}", id);

        return true;
    }
}
