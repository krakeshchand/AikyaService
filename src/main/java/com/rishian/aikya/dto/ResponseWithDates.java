package com.rishian.aikya.dto;

import java.time.LocalDate;

import lombok.Data;
@Data
public class ResponseWithDates {


		private boolean status;
		private int statusCode;
		private String statusMessage;
		private String errorMessage;
		private LocalDate fromDate;
		private LocalDate toDate;
		private Object data;

	}
