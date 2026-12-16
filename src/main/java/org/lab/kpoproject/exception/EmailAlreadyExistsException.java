package org.lab.kpoproject.exception;

public class EmailAlreadyExistsException extends RuntimeException {
    public EmailAlreadyExistsException() {
        super("Пользователь с такой почтой уже есть");
    }
}
