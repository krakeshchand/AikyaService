package com.rishian.aikya.dto;

import lombok.Data;

@Data
public class Response {

	private boolean status;
	private int statusCode;
	private String statusMessage;
	private String errorMessage;
	private Object data;

}