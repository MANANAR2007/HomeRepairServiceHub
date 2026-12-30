package edu.sst.homerepairservicehub.exception;

import edu.sst.homerepairservicehub.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(CustomerProfileNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleCustomerProfileNotFound(
			CustomerProfileNotFoundException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request, Collections.emptyMap());
	}

	@ExceptionHandler(RepairRequestNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleRepairRequestNotFound(
			RepairRequestNotFoundException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request, Collections.emptyMap());
	}

	@ExceptionHandler(DuplicateCustomerProfileEmailException.class)
	public ResponseEntity<ErrorResponse> handleDuplicateCustomerProfileEmail(
			DuplicateCustomerProfileEmailException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.CONFLICT, ex.getMessage(), request, Collections.emptyMap());
	}

	@ExceptionHandler(InvalidRequestException.class)
	public ResponseEntity<ErrorResponse> handleInvalidRequest(
			InvalidRequestException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), request, Collections.emptyMap());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleBodyValidation(
			MethodArgumentNotValidException ex,
			HttpServletRequest request
	) {
		Map<String, String> errors = new LinkedHashMap<>();
		for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
			String message = fieldError.getDefaultMessage() != null
					? fieldError.getDefaultMessage()
					: "Invalid value";
			addError(errors, fieldError.getField(), message);
		}
		for (ObjectError objectError : ex.getBindingResult().getGlobalErrors()) {
			String message = objectError.getDefaultMessage() != null
					? objectError.getDefaultMessage()
					: "Invalid request";
			addError(errors, objectError.getObjectName(), message);
		}
		return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
	}

	@ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class})
	public ResponseEntity<ErrorResponse> handleParameterValidation(
			Exception ex,
			HttpServletRequest request
	) {
		Map<String, String> errors = new LinkedHashMap<>();
		if (ex instanceof ConstraintViolationException violationEx) {
			for (ConstraintViolation<?> violation : violationEx.getConstraintViolations()) {
				String key = extractParameterName(violation.getPropertyPath().toString());
				addError(errors, key, violation.getMessage());
			}
		} else if (ex instanceof HandlerMethodValidationException methodValidationEx) {
			for (ParameterValidationResult result : methodValidationEx.getParameterValidationResults()) {
				if (result instanceof ParameterErrors parameterErrors) {
					for (FieldError fieldError : parameterErrors.getFieldErrors()) {
						String message = fieldError.getDefaultMessage() != null
								? fieldError.getDefaultMessage()
								: "Invalid value";
						addError(errors, fieldError.getField(), message);
					}
					for (ObjectError objectError : parameterErrors.getGlobalErrors()) {
						String message = objectError.getDefaultMessage() != null
								? objectError.getDefaultMessage()
								: "Invalid request";
						addError(errors, objectError.getObjectName(), message);
					}
				} else {
					String parameterName = result.getMethodParameter().getParameterName();
					String key = (parameterName != null && !parameterName.isBlank()) ? parameterName : "parameter";
					for (MessageSourceResolvable error : result.getResolvableErrors()) {
						String message = error.getDefaultMessage() != null
								? error.getDefaultMessage()
								: "Invalid value";
						addError(errors, key, message);
					}
				}
			}
		}
		return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
	}

	@ExceptionHandler({
			HttpMessageNotReadableException.class,
			MethodArgumentTypeMismatchException.class,
			MissingServletRequestParameterException.class,
			MissingPathVariableException.class
	})
	public ResponseEntity<ErrorResponse> handleMalformedRequest(
			Exception ex,
			HttpServletRequest request
	) {
		if (ex instanceof HttpMessageNotReadableException) {
			return buildResponse(
					HttpStatus.BAD_REQUEST,
					"Malformed or unreadable request body",
					request,
					Collections.emptyMap()
			);
		}
		if (ex instanceof MethodArgumentTypeMismatchException mismatchEx) {
			String parameterName = mismatchEx.getName();
			String expectedType = mismatchEx.getRequiredType() != null
					? mismatchEx.getRequiredType().getSimpleName()
					: "valid type";
			String detail = "Expected " + expectedType;
			return buildResponse(
					HttpStatus.BAD_REQUEST,
					"Invalid value for parameter '" + parameterName + "'",
					request,
					Map.of(parameterName, detail)
			);
		}
		if (ex instanceof MissingServletRequestParameterException missingEx) {
			String parameterName = missingEx.getParameterName();
			return buildResponse(
					HttpStatus.BAD_REQUEST,
					"Missing required parameter '" + parameterName + "'",
					request,
					Map.of(parameterName, "Parameter is required")
			);
		}
		if (ex instanceof MissingPathVariableException missingPathEx) {
			String variableName = missingPathEx.getVariableName();
			return buildResponse(
					HttpStatus.BAD_REQUEST,
					"Missing required path variable '" + variableName + "'",
					request,
					Map.of(variableName, "Path variable is required")
			);
		}
		return buildResponse(HttpStatus.BAD_REQUEST, "Malformed request", request, Collections.emptyMap());
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMethodNotAllowed(
			HttpRequestMethodNotSupportedException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.METHOD_NOT_ALLOWED, ex.getMessage(), request, Collections.emptyMap());
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleUnsupportedMediaType(
			HttpMediaTypeNotSupportedException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ex.getMessage(), request, Collections.emptyMap());
	}

	@ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
	public ResponseEntity<ErrorResponse> handleNotAcceptable(
			HttpMediaTypeNotAcceptableException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.NOT_ACCEPTABLE, ex.getMessage(), request, Collections.emptyMap());
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ErrorResponse> handleNoResourceFound(
			NoResourceFoundException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.NOT_FOUND, "Resource not found", request, Collections.emptyMap());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> catchAll(
			Exception ex,
			HttpServletRequest request
	) {
		log.error("Unhandled exception while processing {} {}", request.getMethod(), request.getRequestURI(), ex);
		return buildResponse(
				HttpStatus.INTERNAL_SERVER_ERROR,
				"Internal server error",
				request,
				Collections.emptyMap()
		);
	}

	private ResponseEntity<ErrorResponse> buildResponse(
			HttpStatus status,
			String message,
			HttpServletRequest request,
			Map<String, String> errors
	) {
		ErrorResponse body = new ErrorResponse(
				status.value(),
				message,
				request.getRequestURI(),
				errors
		);
		return ResponseEntity.status(status).body(body);
	}

	private void addError(Map<String, String> errors, String key, String message) {
		errors.merge(key, message, (existing, incoming) ->
				existing.equals(incoming) ? existing : existing + "; " + incoming
		);
	}

	private String extractParameterName(String propertyPath) {
		if (propertyPath == null || propertyPath.isBlank()) {
			return "parameter";
		}
		int lastDot = propertyPath.lastIndexOf('.');
		return lastDot >= 0 ? propertyPath.substring(lastDot + 1) : propertyPath;
	}
}
