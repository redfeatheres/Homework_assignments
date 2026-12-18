package org.redfeather.exception;

/**
 * Исключение, возникающее при попытке создать или обновить
 * пользователя с уже используемым адресом электронной почты.
 */
public class EmailAlreadyExistsException extends IllegalArgumentException {

    /**
     * Создаёт исключение с указанным сообщением об ошибке.
     *
     * @param message описание причины возникновения исключения
     */
    public EmailAlreadyExistsException(String message) {
        super(message);
    }
}
