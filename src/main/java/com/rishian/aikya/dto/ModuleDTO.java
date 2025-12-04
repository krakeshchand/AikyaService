package com.rishian.aikya.dto;

import java.io.Serializable;
import java.util.List;

import lombok.Data;

@Data
public class ModuleDTO implements Serializable {


	private Long id;

	private String name;

	private String description;
	
	private boolean required;
	private boolean appownerOnly;

	private List<MenuDTO> menuDTOs;

	private double price;

}
