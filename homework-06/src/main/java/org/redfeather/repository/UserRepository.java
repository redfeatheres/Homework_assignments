
package org.redfeather.repository;

import org.redfeather.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Репозиторий для работы с пользователями в базе данных.
 * Предоставляет стандартные CRUD-операции
 * и дополнительные методы поиска.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Проверяет наличие пользователя с указанным email.
     *
     * @param email адрес электронной почты
     * @return true, если пользователь существует, иначе false
     */
    boolean existsByEmail(String email);

    /**
     * Проверяет наличие пользователя с указанным email,
     * исключая пользователя с заданным идентификатором.
     *
     * @param email адрес электронной почты
     * @param id    идентификатор исключаемого пользователя
     * @return true, если email используется другим пользователем
     */
    boolean existsByEmailAndIdNot(String email, Long id);

    /**
     * Выполняет поиск пользователей по имени.
     *
     * @param name имя пользователя
     * @return список найденных пользователей
     */
    List<User> findByName(String name);

    /**
     * Выполняет поиск пользователей по возрасту.
     *
     * @param age возраст пользователя
     * @return список найденных пользователей
     */
    List<User> findByAge(Integer age);

    /**
     * Выполняет поиск пользователей по адресу электронной почты.
     *
     * @param email адрес электронной почты
     * @return список найденных пользователей
     */
    List<User> findByEmail(String email);

    /**
     * Выполняет поиск пользователей по диапазону даты
     * и времени создания.
     *
     * @param from начало диапазона включительно
     * @param to   конец диапазона исключительно
     * @return список пользователей, созданных в указанном диапазоне
     */
    List<User> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            LocalDateTime from, LocalDateTime to);
}
