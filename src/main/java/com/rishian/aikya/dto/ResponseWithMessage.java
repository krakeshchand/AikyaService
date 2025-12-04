package com.rishian.aikya.dto;

import lombok.Data;
@Data
public class ResponseWithMessage {

	private boolean status;
	private int statusCode;
	private String statusMessage;
	private String errorMessage;
	private String message;
	private Object data;

}
