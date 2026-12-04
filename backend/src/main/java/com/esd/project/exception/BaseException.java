package com.esd.project.exception;

import org.springframework.http.HttpStatusCode;

public abstract class BaseException extends RuntimeException {

	private final HttpStatusCode statusCode;

	protected BaseException(String message, int statusCode) {
		super(message);
		this.statusCode = HttpStatusCode.valueOf(statusCode);
	}

	public HttpStatusCode getStatusCode() {
		return statusCode;
	}
}
