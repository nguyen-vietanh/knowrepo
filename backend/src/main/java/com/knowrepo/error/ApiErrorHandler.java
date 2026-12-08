package com.knowrepo.error;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.metadata.ConstraintDescriptor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class ApiErrorHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler(ApiException.class)
	ResponseEntity<ApiError> handleApiException(ApiException exception) {
		return ResponseEntity.status(exception.getStatus())
			.body(ApiError.withoutDetails(exception.getCode(), exception.getMessage()));
	}

	@ExceptionHandler(ValuesValidationException.class)
	ResponseEntity<ApiError> handleValuesValidation(ValuesValidationException exception) {
		return ResponseEntity.badRequest()
			.body(new ApiError(ErrorCode.VALIDATION_FAILED, exception.getMessage(), exception.getDetails()));
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<ApiError> handleUnexpected(Exception exception) {
		log.error("Unexpected server error", exception);
		return ResponseEntity.internalServerError()
			.body(ApiError.withoutDetails(ErrorCode.INTERNAL_ERROR, "Unexpected server error"));
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<ErrorDetail> details = exception.getFieldErrors().stream().map(this::toDetail).toList();
		String message = "Request body has " + details.size() + " invalid field(s)";
		return ResponseEntity.status(status).headers(headers)
			.body(new ApiError(ErrorCode.VALIDATION_FAILED, message, details));
	}

	@Override
	protected ResponseEntity<Object> createResponseEntity(
        Object body,
        HttpHeaders headers,
		HttpStatusCode status,
        WebRequest request
    ) {
		ErrorCode code = status.is5xxServerError() ? ErrorCode.INTERNAL_ERROR : ErrorCode.BAD_REQUEST;
		String message = body instanceof ProblemDetail problem ? problem.getDetail() : null;
		return ResponseEntity.status(status).headers(headers).body(ApiError.withoutDetails(code, message));
	}

	private ErrorDetail toDetail(FieldError fieldError) {
		ConstraintDescriptor<?> constraint = fieldError.unwrap(ConstraintViolation.class).getConstraintDescriptor();
		List<String> fields = List.of(fieldError.getField());
		return switch (constraint.getAnnotation()) {
			case NotBlank ignored -> new ErrorDetail(FieldErrorCode.REQUIRED, fields, Map.of());
			case NotNull ignored -> new ErrorDetail(FieldErrorCode.REQUIRED, fields, Map.of());
			case Pattern ignored -> new ErrorDetail(FieldErrorCode.INVALID_FORMAT, fields, Map.of());
			case Size size -> new ErrorDetail(FieldErrorCode.TOO_LONG, fields, Map.of("max", size.max()));
			default -> throw new IllegalStateException("No error code for constraint " + constraint.getAnnotation());
		};
	}
}