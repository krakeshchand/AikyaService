package com.rishian.aikya.dto;

import java.util.List;

import lombok.Data;

@Data
public class ResponseWithHeaders {

	private boolean status;
	private int statusCode;
	private String statusMessage;
	private String errorMessage;
	private List<String> headers;
	private List<String> days;
	private Object data;
}
