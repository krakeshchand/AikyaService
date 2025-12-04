package com.rishian.aikya.dto;

import java.io.Serializable;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ScreenDTO implements Serializable {

	private Long id;

	private String name;

	private String path;
	
	private List<EndpointDTO> endpoints;

	private String fileName;

	private String fileType;
	
	private byte[] icon;
	
	private double latestPrice;
	
	private double currentPrice;
}
