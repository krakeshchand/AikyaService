package com.rishian.aikya.dto;

import java.io.Serializable;
import java.util.List;

import org.springframework.stereotype.Component;

import lombok.Data;

@Data
@Component
public class LocationDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	 
	private String name;
 
	private String address1;
 
	private String address2;
 
	private String city;
 
	private Long stateId;
 
	private String stateName;
 
	private Long countryId;
 
	private String countryName;
 
	private String zipCode;
 
	private boolean headOffice;
 
	private boolean deleted;
 
	private Long organizationId;
	private byte[] handBook;
	private String handBookName;
 
	private String handBookType;
	private String month;
	private int dayOfMonth;
	private List<Long>hrManagersIds;
 
	private String timeZone;
	private String offSet;
	
	public void clearUnwantedCollections(LocationDTO locationDTO) {
		this.id = null;
		this.name = null;
		this.address1 = null;
		this.address2 = null;
		this.city = null;
		this.stateId = null;
		this.stateName = null;
		this.countryId = null;
		this.countryName = null;
		this.zipCode = null;
		this.headOffice = false;
		this.deleted = false;
		this.organizationId = null;
		this.handBook = null;
		this.handBookName = null;
		this.handBookType = null;
	}
	
}
