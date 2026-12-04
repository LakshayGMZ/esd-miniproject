package com.esd.project.controller;

import com.esd.project.exception.BaseException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(BaseException.class)
	public ResponseEntity<ApiErrorResponse> handleBaseException(BaseException exception) {
		return ResponseEntity.status(exception.getStatusCode())
				.body(new ApiErrorResponse(exception.getMessage(), exception.getStatusCode().value()));
	}

	public record ApiErrorResponse(String message, int statusCode) {
	}
}
