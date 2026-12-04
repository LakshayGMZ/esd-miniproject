package com.esd.project.exception;

public class ApiException extends BaseException {

	public ApiException(String message, int statusCode) {
		super(message, statusCode);
	}
}
