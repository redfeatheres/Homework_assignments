package org.redfeather.validation;

import org.redfeather.model.User;

import java.util.regex.Pattern;

/**
 * Утилитарный класс для проверки корректности
 * данных пользователя.
 */
public final class UserValidator {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private UserValidator() {
    }

    /**
     * Проверяет корректность данных пользователя.
     *
     * @param user проверяемый пользователь
     * @throws IllegalArgumentException если пользователь равен null
     *                                  или содержит некорректные данные
     */
    public static void validateUser(User user) {
        if (user == null) {
            throw new IllegalArgumentException(
                    "User cannot be null"
            );
        }
        validateName(user.getName());
        validateEmail(user.getEmail());
        validateAge(user.getAge());
    }

    /**
     * Проверяет корректность идентификатора пользователя.
     *
     * @param id идентификатор пользователя
     * @throws IllegalArgumentException если идентификатор равен null
     *                                  или не является положительным числом
     */
    public static void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "ID must be a positive number."
            );
        }
    }

    /**
     * Проверяет имя пользователя на наличие содержимого
     * и соответствие допустимой длине.
     *
     * @param name имя пользователя
     * @throws IllegalArgumentException если имя отсутствует,
     *                                  состоит только из пробелов
     *                                  или превышает 256 символов
     */
    public static void validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Name cannot be null or empty"
            );
        }
        if (name.length() > 256) {
            throw new IllegalArgumentException(
                    "Name must not exceed 256 characters."
            );
        }
    }

    /**
     * Проверяет корректность возраста пользователя.
     *
     * @param age возраст пользователя
     * @throws IllegalArgumentException если возраст равен null
     *                                  или является отрицательным числом
     */
    public static void validateAge(Integer age) {
        if (age == null || age < 0) {
            throw new IllegalArgumentException(
                    "Age must be a non-negative integer."
            );
        }
    }

    /**
     * Проверяет наличие, длину и формат
     * адреса электронной почты.
     *
     * @param email адрес электронной почты
     * @throws IllegalArgumentException если адрес отсутствует,
     *                                  превышает допустимую длину
     *                                  или имеет некорректный формат
     */
    public static void validateEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email cannot be null or empty"
            );
        }
        if (email.length() > 256) {
            throw new IllegalArgumentException(
                    "Email must not exceed 256 characters."
            );
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalArgumentException(
                    "Email address is invalid"
            );
        }
    }
}
