package ru.practicum.shareit;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import ru.practicum.shareit.exceptions.AlreadyExistsException;
import ru.practicum.shareit.exceptions.ErrorHandler;
import ru.practicum.shareit.exceptions.ForbiddenException;
import ru.practicum.shareit.exceptions.NotFoundException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class ErrorHandlerTest {
    private final ErrorHandler errorHandler = new ErrorHandler();

    @Test
    void handleNotFoundException() {
        ResponseEntity<Map<String, String>> response = errorHandler.handleNotFoundException(new NotFoundException("Объект не найден"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(Map.of("error", "Объект не найден"), response.getBody());
    }

    @Test
    void handleAlreadyExistsException() {
        ResponseEntity<Map<String, String>> response = errorHandler.handleAlreadyExistsException(new AlreadyExistsException("Объект уже существует"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(Map.of("error", "Объект уже существует"), response.getBody());
    }

    @Test
    void handleIllegalArgumentException() {
        ResponseEntity<Map<String, String>> response = errorHandler.handleIllegalArgumentException(new IllegalArgumentException("Некорректные данные"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(Map.of("error", "Некорректные данные"), response.getBody());
    }

    @Test
    void handleMethodArgumentNotValidException() {
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);

        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "object");

        bindingResult.addError(new FieldError("object", "name", "Не может быть пустым"));

        when(exception.getBindingResult()).thenReturn(bindingResult);

        ResponseEntity<Map<String, String>> response =
                errorHandler.handleMethodArgumentNotValidException(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(
                Map.of("error", "name: Не может быть пустым"),
                response.getBody());
    }

    @Test
    void handleMethodArgumentNotValidExceptionWithoutFieldErrors() {
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);

        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "object");

        when(exception.getBindingResult()).thenReturn(bindingResult);

        ResponseEntity<Map<String, String>> response =
                errorHandler.handleMethodArgumentNotValidException(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(Map.of("error", "Некорректные данные"), response.getBody());
    }

    @Test
    void handleForbiddenException() {
        ResponseEntity<Map<String, String>> response = errorHandler.handleForbiddenException(new ForbiddenException("Доступ запрещен"));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals(Map.of("error", "Доступ запрещен"), response.getBody());
    }

    @Test
    void handleException() {
        ResponseEntity<Map<String, String>> response = errorHandler.handleException(new RuntimeException("Unexpected error"));

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode());

        assertEquals(
                Map.of("error", "Произошла ошибка на сервере"),
                response.getBody());
    }

    @Test
    void handleBadRequestExceptions() {
        ResponseEntity<Map<String, String>> response = errorHandler.handleBadRequestExceptions(new IllegalArgumentException("Неверный параметр"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(
                Map.of("error", "Некорректный запрос: Неверный параметр"),
                response.getBody());
    }

    @Test
    void handleNoResourceFoundException() {
        ResponseEntity<Map<String, String>> response = errorHandler.handleNoResourceFoundException(new NoResourceFoundException(HttpMethod.GET, "/unknown"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(Map.of("error", "Ресурс не найден"), response.getBody());
    }
}
