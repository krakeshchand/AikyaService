package com.rishian.aikya.dto;

import java.util.List;

import lombok.Data;

@Data
public class MenuDTO {

	private Long id;
	private String name;
	private List<ScreenDTO> screenDTOs;
	private List<Long> screens;
	private boolean dashboard;

	private String fileName;

	private String fileType;

	private byte[] icon;
	
	private double screensTotalPrice;

	

}
