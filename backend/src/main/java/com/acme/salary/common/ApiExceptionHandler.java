package com.acme.salary.common;

import com.acme.salary.domain.Currencies.UnknownCountryException;
import java.util.List;
import java.util.Map;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Maps exceptions to one error shape: {@code {"detail": "message"}}, or for field validation {@code
 * {"detail": [{"loc": ["body", "salary"], "msg": "..."}]}}. The React client renders both.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

  private static final HttpStatus UNPROCESSABLE = HttpStatus.UNPROCESSABLE_ENTITY;

  public record FieldError(List<String> loc, String msg) {}

  @ExceptionHandler(NotFoundException.class)
  ResponseEntity<Map<String, Object>> notFound(NotFoundException e) {
    return error(HttpStatus.NOT_FOUND, e.getMessage());
  }

  @ExceptionHandler(NoResourceFoundException.class)
  ResponseEntity<Map<String, Object>> noRoute(NoResourceFoundException e) {
    return error(HttpStatus.NOT_FOUND, "Not Found");
  }

  @ExceptionHandler(ConflictException.class)
  ResponseEntity<Map<String, Object>> conflict(ConflictException e) {
    return error(HttpStatus.CONFLICT, e.getMessage());
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  ResponseEntity<Map<String, Object>> integrity(DataIntegrityViolationException e) {
    // Last line of defence (e.g. two concurrent creates with the same email).
    return error(HttpStatus.CONFLICT, "Employee violates a uniqueness constraint");
  }

  @ExceptionHandler({BusinessRuleException.class, UnknownCountryException.class})
  ResponseEntity<Map<String, Object>> businessRule(RuntimeException e) {
    return error(UNPROCESSABLE, e.getMessage());
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<Map<String, Object>> invalidBody(MethodArgumentNotValidException e) {
    List<FieldError> errors =
        e.getBindingResult().getFieldErrors().stream()
            .map(f -> new FieldError(List.of("body", snake(f.getField())), f.getDefaultMessage()))
            .toList();
    return ResponseEntity.status(UNPROCESSABLE).body(Map.of("detail", errors));
  }

  @ExceptionHandler(HandlerMethodValidationException.class)
  ResponseEntity<Map<String, Object>> invalidParams(HandlerMethodValidationException e) {
    List<FieldError> errors =
        e.getParameterValidationResults().stream()
            .flatMap(
                r ->
                    r.getResolvableErrors().stream()
                        .map(
                            err ->
                                new FieldError(
                                    List.of("query", paramName(r.getMethodParameter())),
                                    err.getDefaultMessage())))
            .toList();
    return ResponseEntity.status(UNPROCESSABLE).body(Map.of("detail", errors));
  }

  @ExceptionHandler({
    HttpMessageNotReadableException.class,
    MethodArgumentTypeMismatchException.class,
    MissingServletRequestParameterException.class
  })
  ResponseEntity<Map<String, Object>> unreadable(Exception e) {
    String message =
        e instanceof MethodArgumentTypeMismatchException m
            ? "Invalid value for '" + m.getName() + "'"
            : "Malformed request: " + rootMessage(e);
    return error(UNPROCESSABLE, message);
  }

  private static ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
    return ResponseEntity.status(status).body(Map.of("detail", message));
  }

  private static String rootMessage(Throwable e) {
    Throwable t = e;
    while (t.getCause() != null) {
      t = t.getCause();
    }
    String m = t.getMessage();
    return m == null ? t.getClass().getSimpleName() : m.lines().findFirst().orElse(m);
  }

  /** The name the client used (e.g. page_size), not the Java parameter name. */
  private static String paramName(MethodParameter p) {
    RequestParam rp = p.getParameterAnnotation(RequestParam.class);
    return rp != null && !rp.name().isEmpty() ? rp.name() : p.getParameterName();
  }

  private static String snake(String camel) {
    return camel.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
  }
}
