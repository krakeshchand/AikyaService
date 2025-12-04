package com.rishian.aikya.dto;

import java.io.Serializable;
import java.util.List;

import lombok.Data;

@Data
public class PackageDTO implements Serializable {

	private Long id;
	
	private String name;
	
	private List<ModuleDTO> modules;

	private List<SlabDTO> slabs;

	private Double total;

	private boolean active;
	
	private boolean free;
	
	private Long orderNumber;
	
	private Long subscriberscount;
	
}
