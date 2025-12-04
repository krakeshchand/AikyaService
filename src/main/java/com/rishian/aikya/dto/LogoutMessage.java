package com.rishian.aikya.dto;

import lombok.Data;

@Data
public class LogoutMessage {

	public LogoutMessage(String id, String env, String type) {
		super();
		this.id = id;
		this.env = env;
		this.type = type;
	}
	private String id;
	private String env;
	private String type;
}
