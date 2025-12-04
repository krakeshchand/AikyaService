package com.rishian.aikya.dto;

import lombok.Data;
@Data
public class EndpointDTO {
	private Long id;
	private String controllerName;
	private String methodName;
	private String url;
	private String description;
	
	

}
