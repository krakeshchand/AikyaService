package com.rishian.aikya.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;
@Data
public class UsersDTO implements Serializable {

	private static final long serialVersionUID = 1L;
	private Long id;
	private String username;
	private boolean locked;
	private boolean deleted;
	private int counter;
	private LocalDateTime lastPasswordModifiedDate;
	private String password;
	private Long roleId;
	private String roleName;
	private String email;
	private Long employeeId;

	private Long clientResourceId;
	private String employeeName;
	private String firstName;
	private String lastName;
	private Long organizationId;
	private String organizationName;
	private Long createdBy;
	private Long updatedBy;
	private LocalDateTime createdDate;
	private LocalDateTime modifiedDate;
	private RoleDTO role;
	
	// A short-lived token just to verify MFA
	private boolean mfaEnabled;
	private String mfaSecret;

}
