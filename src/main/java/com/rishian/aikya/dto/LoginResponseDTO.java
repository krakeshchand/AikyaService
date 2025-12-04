package com.rishian.aikya.dto;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import lombok.Data;

@Data 
public class LoginResponseDTO implements Serializable {

	private static final long serialVersionUID = 6194640306714126219L;
	private Long userId;
	private String username;
 
	private String code;
 
	private String email;
	
	private boolean handbook;
 
	private String firstName;
 
	private String lastName;
 
	private Long organizationId;
 
	private String organizationName;
 
	private Long employeeId;
	private byte[] logo;
 
	private List<MenuDTO> menus;
 
	private List<ScreenDTO> paths;
 
	private Long locationId;
 
	private String locationName;
	private byte[] photo;
 
	private boolean preNotification;
 
	private boolean contentCreator;
 
	private String gender;

	private String password;
	
	private boolean announcement;
	private boolean leavebalance;
	private boolean todayCelebrations;
	private boolean todayLeaves;
	private boolean upcomingCelebrations;
	private boolean upcomingLeaves;
	private boolean upcomingHolidays;
	private boolean pendingActions;
	private boolean profileEditable;
	
	private LocalDate dateOfJoining;
	private List<Long> allowedLocations;

	private LocalDateTime dayStart;
	private LocalDateTime dayEnd;
	
	private Long resourceId;
	
	private String token;
	
	// A short-lived token just to verify MFA
	private boolean mfaEnabled;
	private String tempToken;
	private boolean mfaSetupRequired;  // For users who DO NOT HAVE MFA (Need to setup)
	
}
