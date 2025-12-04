package com.rishian.aikya.exceptions;

public class GlobalException extends RuntimeException {

	private static final long serialVersionUID = -7201943006201934625L;

	public GlobalException() {
		super();
	}

	public GlobalException(String message, Throwable cause, boolean enableSuppression, boolean writableStackTrace) {
		super(message, cause, enableSuppression, writableStackTrace);
	}

	public GlobalException(String message, Throwable cause) {
		super(message, cause);
	}

	public GlobalException(String message) {
		super(message);
	}

	public GlobalException(Throwable cause) {
		super(cause);
	}

}
