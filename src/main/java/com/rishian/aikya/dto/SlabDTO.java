package com.rishian.aikya.dto;

import java.io.Serializable;
import java.util.List;

import lombok.Data;

@Data
public class SlabDTO implements Serializable {


	private Long id;

	private Long fromRange;

	private Long toRange;

	private Double price;

	private Double discount;
	
	private Double perUnit;

	private Double afterDiscount;
}
