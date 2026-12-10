
package org.redfeather.service;

import org.redfeather.exception.EmailAlreadyExistsException;
import org.redfeather.model.User;
import org.redfeather.repository.UserRepository;
import org.redfeather.validation.UserValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Сервис управления пользователями.
 * Предоставляет операции создания, поиска,
 * обновления и удаления пользователей.
 */
public interface UserService {


    /**
     * Создаёт нового пользователя.
     *
     * @param user данные нового пользователя
     * @return созданный пользователь
     * @throws IllegalArgumentException если данные некорректны
     * @throws EmailAlreadyExistsException если email уже используется
     */
    public User createUser(User user);

    /**
     * Возвращает пользователя по идентификатору.
     *
     * @param id идентификатор пользователя
     * @return найденный пользователь или null
     * @throws IllegalArgumentException если идентификатор некорректен
     */
    public User getUserById(Long id);

    /**
     * Выполняет поиск пользователей по имени.
     *
     * @param name имя пользователя
     * @return список найденных пользователей
     * @throws IllegalArgumentException если имя некорректно
     */
    public List<User> findByName(String name);

    /**
     * Выполняет поиск пользователей по возрасту.
     *
     * @param age возраст пользователя
     * @return список найденных пользователей
     * @throws IllegalArgumentException если возраст некорректен
     */
    public List<User> findByAge(Integer age);

    /**
     * Выполняет поиск пользователей по электронной почте.
     *
     * @param email адрес электронной почты
     * @return список найденных пользователей
     * @throws IllegalArgumentException если email некорректен
     */
    public List<User> findByEmail(String email) ;

    /**
     * Выполняет поиск пользователей по дате создания.
     *
     * @param date дата создания пользователя
     * @return список пользователей, созданных в указанную дату
     * @throws IllegalArgumentException если дата равна null
     */
    public List<User> findByCreatedDate(LocalDate date);

    /**
     * Возвращает всех зарегистрированных пользователей.
     *
     * @return список пользователей
     */
    public List<User> getAllUsers();

    /**
     * Обновляет данные существующего пользователя.
     *
     * @param id идентификатор пользователя
     * @param user новые данные пользователя
     * @return обновлённый пользователь или null, если он не найден
     * @throws IllegalArgumentException если параметры некорректны
     * @throws EmailAlreadyExistsException если email занят другим пользователем
     */
    public User updateUser(Long id, User user);

    /**
     * Удаляет пользователя по идентификатору.
     *
     * @param id идентификатор пользователя
     * @return true, если пользователь удалён, иначе false
     * @throws IllegalArgumentException если идентификатор некорректен
     */
    public boolean deleteUser(Long id);
}
