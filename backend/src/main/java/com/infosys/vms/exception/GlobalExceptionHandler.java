package com.infosys.vms.exception;

import com.infosys.vms.dto.response.ErrorResponseDTO;
import com.infosys.vms.validation.ValidationMessages;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.LazyInitializationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Single place for every exception in the backend.
 *
 * Design rules:
 *   - `message` is ALWAYS a short, friendly, user-facing string. Never the raw exception text.
 *   - `error` is a short title used by the UI (e.g. "Invalid Credentials").
 *   - `fieldErrors` (when present) maps field name -> friendly message for form validation.
 *   - Internal technical detail is only written to the server log, never to the client.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // ================================================================
    //                     CUSTOM DOMAIN EXCEPTIONS
    // ================================================================

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleNotFound(ResourceNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "Not Found",
                safe(ex.getMessage(), ValidationMessages.ERR_NOT_FOUND), null);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ErrorResponseDTO> handleDuplicate(DuplicateResourceException ex) {
        return build(HttpStatus.CONFLICT, "Already Exists",
                safe(ex.getMessage(), ValidationMessages.ERR_DUPLICATE), null);
    }

    @ExceptionHandler(UnauthorizedAccessException.class)
    public ResponseEntity<ErrorResponseDTO> handleUnauthorizedAccess(UnauthorizedAccessException ex) {
        return build(HttpStatus.FORBIDDEN, "Access Denied",
                safe(ex.getMessage(), ValidationMessages.ERR_ACCESS_DENIED), null);
    }

    @ExceptionHandler(BusinessRuleViolationException.class)
    public ResponseEntity<ErrorResponseDTO> handleBusinessRule(BusinessRuleViolationException ex) {
        return build(HttpStatus.UNPROCESSABLE_ENTITY, "Action Not Allowed",
                safe(ex.getMessage(), ValidationMessages.ERR_BUSINESS_RULE), null);
    }

    @ExceptionHandler(DeadlineExpiredException.class)
    public ResponseEntity<ErrorResponseDTO> handleDeadline(DeadlineExpiredException ex) {
        return build(HttpStatus.BAD_REQUEST, "Deadline Passed",
                safe(ex.getMessage(), ValidationMessages.ERR_DEADLINE), null);
    }

    // ================================================================
    //                         VALIDATION
    // ================================================================

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> handleBeanValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(fe ->
                errors.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, "Validation Failed",
                firstOr(errors, ValidationMessages.ERR_VALIDATION), errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponseDTO> handleConstraint(ConstraintViolationException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(v ->
                errors.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
        return build(HttpStatus.BAD_REQUEST, "Validation Failed",
                firstOr(errors, ValidationMessages.ERR_VALIDATION), errors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDTO> handleUnreadable(HttpMessageNotReadableException ex) {
        log.debug("Unreadable request body", ex);
        return build(HttpStatus.BAD_REQUEST, "Bad Request", ValidationMessages.ERR_JSON_PARSE, null);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponseDTO> handleMissingParam(MissingServletRequestParameterException ex) {
        return build(HttpStatus.BAD_REQUEST, "Bad Request",
                "Missing required parameter: " + ex.getParameterName(), null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponseDTO> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return build(HttpStatus.BAD_REQUEST, "Bad Request", ValidationMessages.ERR_PARAM_TYPE, null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponseDTO> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex) {
        return build(HttpStatus.METHOD_NOT_ALLOWED, "Method Not Allowed",
                ValidationMessages.ERR_METHOD_NOT_ALLOWED, null);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponseDTO> handleUnsupportedMedia(HttpMediaTypeNotSupportedException ex) {
        return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported Media",
                ValidationMessages.ERR_UNSUPPORTED_MEDIA, null);
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleNoHandler(NoHandlerFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "Not Found",
                "The requested endpoint does not exist.", null);
    }

    // ================================================================
    //                     SECURITY / AUTHENTICATION
    // ================================================================

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponseDTO> handleBadCreds(BadCredentialsException ex) {
        return build(HttpStatus.UNAUTHORIZED, "Invalid Credentials",
                ValidationMessages.ERR_INVALID_CREDENTIALS, null);
    }

    @ExceptionHandler(LockedException.class)
    public ResponseEntity<ErrorResponseDTO> handleLocked(LockedException ex) {
        return build(HttpStatus.UNAUTHORIZED, "Account Locked",
                ValidationMessages.ERR_ACCOUNT_LOCKED, null);
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ErrorResponseDTO> handleDisabled(DisabledException ex) {
        return build(HttpStatus.UNAUTHORIZED, "Account Inactive",
                ValidationMessages.ERR_ACCOUNT_INACTIVE, null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponseDTO> handleAccessDenied(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, "Access Denied",
                ValidationMessages.ERR_ACCESS_DENIED, null);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponseDTO> handleAuth(AuthenticationException ex) {
        return build(HttpStatus.UNAUTHORIZED, "Authentication Required",
                ValidationMessages.ERR_AUTH_REQUIRED, null);
    }

    @ExceptionHandler(ExpiredJwtException.class)
    public ResponseEntity<ErrorResponseDTO> handleJwtExpired(ExpiredJwtException ex) {
        return build(HttpStatus.UNAUTHORIZED, "Session Expired",
                ValidationMessages.ERR_JWT_EXPIRED, null);
    }

    @ExceptionHandler(JwtException.class)
    public ResponseEntity<ErrorResponseDTO> handleJwt(JwtException ex) {
        return build(HttpStatus.UNAUTHORIZED, "Invalid Session",
                ValidationMessages.ERR_JWT_INVALID, null);
    }

    // ================================================================
    //                      PERSISTENCE / UPLOAD
    // ================================================================

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseDTO> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("DataIntegrityViolation: {}", ex.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT, "Conflict",
                ValidationMessages.ERR_DATA_INTEGRITY, null);
    }

    @ExceptionHandler(LazyInitializationException.class)
    public ResponseEntity<ErrorResponseDTO> handleLazyInit(LazyInitializationException ex) {
        log.error("LazyInitializationException leaked to controller - check @Transactional on service", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Server Error",
                ValidationMessages.ERR_LAZY_INIT, null);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponseDTO> handleUploadSize(MaxUploadSizeExceededException ex) {
        return build(HttpStatus.PAYLOAD_TOO_LARGE, "File Too Large",
                ValidationMessages.ERR_FILE_TOO_LARGE, null);
    }

    // ================================================================
    //                           FALLBACKS
    // ================================================================

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponseDTO> handleIllegalArgument(IllegalArgumentException ex) {
        return build(HttpStatus.BAD_REQUEST, "Bad Request",
                safe(ex.getMessage(), ValidationMessages.ERR_VALIDATION), null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleGeneric(Exception ex) {
        log.error("Unhandled exception at controller boundary", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Server Error",
                ValidationMessages.ERR_UNEXPECTED, null);
    }

    // ================================================================
    //                           HELPERS
    // ================================================================

    private ResponseEntity<ErrorResponseDTO> build(HttpStatus status, String error, String message,
                                                   Map<String, String> fieldErrors) {
        ErrorResponseDTO body = ErrorResponseDTO.builder()
                .error(error)
                .message(message)
                .status(status.value())
                .fieldErrors(fieldErrors)
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(status).body(body);
    }

    /** Return the first given string if not blank, otherwise the fallback. */
    private static String safe(String primary, String fallback) {
        return (primary == null || primary.isBlank()) ? fallback : primary;
    }

    /** Return the first value of a field-errors map, or the fallback. */
    private static String firstOr(Map<String, String> fieldErrors, String fallback) {
        return fieldErrors.values().stream().findFirst().orElse(fallback);
    }
}
