package com.rishian.aikya.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;

@Data
public class ClientResourceDTO implements Serializable {
	private static final long serialVersionUID = 4171999543999508905L;
	private Long id;
	private String name;
	private String email;
	private Long countryId;
	private String phoneNumber;

	private Long organizationId;
	
	private String organizationName;
	
	private Long createdBy;
	private LocalDateTime createdDate;
	private Long modifiedBy;
	private LocalDateTime modifiedDate;
	private boolean deleted;
	private Long projectClientId;
	private String projectClientName;
	
	private String username;
}

