package org.lab.kpoproject.exception;

import io.jsonwebtoken.JwtException;
import jakarta.persistence.EntityNotFoundException;
import org.lab.kpoproject.dto.ResponseMessage;
import org.springframework.amqp.AmqpException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mail.MailException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ResponseMessage> validation(
            final MethodArgumentNotValidException e) {
        final String message = e.getBindingResult().getAllErrors().stream()
                .map(error -> error.getDefaultMessage())
                .findFirst().orElse("Некорректный запрос");
        return response(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler({
        IllegalArgumentException.class,
        HttpMessageNotReadableException.class,
        ServletRequestBindingException.class
    })
    public ResponseEntity<ResponseMessage> badRequest() {
        return response(HttpStatus.BAD_REQUEST, "Некорректный запрос");
    }

    @ExceptionHandler({
        EmailAlreadyExistsException.class,
        DataIntegrityViolationException.class
    })
    public ResponseEntity<ResponseMessage> conflict() {
        return response(HttpStatus.CONFLICT,
                "Пользователь с такой почтой уже есть");
    }

    @ExceptionHandler(RepairConflictException.class)
    public ResponseEntity<ResponseMessage> repairConflict(
            final RepairConflictException e) {
        return response(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ResponseMessage> authentication() {
        return response(HttpStatus.UNAUTHORIZED,
                "Неверная почта или пароль");
    }

    @ExceptionHandler({
        JwtException.class, TokenIsntValidException.class,
        TokenNotEqualsException.class, KeyNotFoundException.class
    })
    public ResponseEntity<ResponseMessage> token() {
        return response(HttpStatus.UNAUTHORIZED,
                "Токен недействителен или просрочен");
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ResponseMessage> notFound() {
        return response(HttpStatus.NOT_FOUND, "Запись не найдена");
    }

    @ExceptionHandler({
        RedisConnectionFailureException.class, QueryTimeoutException.class,
        MailException.class, AmqpException.class
    })
    public ResponseEntity<ResponseMessage> unavailable() {
        return response(HttpStatus.SERVICE_UNAVAILABLE,
                "Внешний сервис временно недоступен");
    }

    private ResponseEntity<ResponseMessage> response(
            final HttpStatus status,
            final String message) {
        return ResponseEntity.status(status)
                .body(new ResponseMessage(message, status));
    }
}
