package com.rishian.aikya.dto;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Component;

import lombok.Data;

@Data
@Component
public class OrganizationDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;

	private String name;

	private String website;

	private int gratitudePeriod;

	private LocalDate foundationDate;

	private boolean deleted;

	private int noOfDaysForPasswordExpiry;

	private int maxNoOfAllowedLoginAttempts;

	private Long createdBy;

	private Long modifiedBy;

	private LocalDateTime createdDate;

	private LocalDateTime modifiedDate;

	private List<Long> moduleIds;

	private byte[] logo;

	private byte[] handBook;

	private String fileName;

	private String fileType;

	private String handBookName;

	private String handBookType;

	private Long locationId;

	private String locationName;
	private String countryName;
	private String stateName;

	private String address1;

	private String address2;

	private String city;

	private Long stateId;

	private Long countryId;

	private String ZipCode;

	private boolean headOffice;

	private Long employeeId;

	private String employmentTypeName;

	private Long userId;

	private String username;

	private String email;

	private String firstName;

	private String lastName;

	private String phoneNumber;

	private String alternateEmail;

	private String alternatePhoneNumber;

	private boolean isActive;

	private boolean isEmailVerified;

	private Long packageId;
	
	private String packageName;
	
	private String slabRange;

	private Long slabId;
	
	private Boolean self;
	
	private Long subscriptionId;
	
	private boolean termsagreed;
	
	public void clearUnwantedCollections(OrganizationDTO organizationDTO) {
		// No collections to clear in OrganizationDTO as of now
		organizationDTO.id = null;
		organizationDTO.createdBy = null;
		organizationDTO.modifiedBy = null;
		organizationDTO.createdDate = null;
		organizationDTO.modifiedDate = null;
		organizationDTO.name = null;
		organizationDTO.website = null;
		organizationDTO.gratitudePeriod = 0;
		organizationDTO.foundationDate = null;
		organizationDTO.deleted = false;
		organizationDTO.noOfDaysForPasswordExpiry = 0;
		organizationDTO.maxNoOfAllowedLoginAttempts = 0;
		if (organizationDTO.moduleIds != null)
			this.moduleIds = null;
		organizationDTO.logo = null;
		organizationDTO.handBook = null;
		organizationDTO.fileName = null;
		organizationDTO.fileType = null;
		organizationDTO.handBookName = null;
		organizationDTO.handBookType = null;
		organizationDTO.locationId = null;
		organizationDTO.locationName = null;
		organizationDTO.countryName = null;
		organizationDTO.stateName = null;
		organizationDTO.address1 = null;
		organizationDTO.address2 = null;
		organizationDTO.city = null;
		organizationDTO.stateId = null;
		organizationDTO.countryId = null;
		organizationDTO.ZipCode = null;
		organizationDTO.headOffice = false;
		
		 organizationDTO.employeeId = null;
		 organizationDTO.employmentTypeName = null;
		 organizationDTO.userId = null;
		 organizationDTO.username = null;
		 organizationDTO.email = null;
		 organizationDTO.firstName = null;
		 organizationDTO.lastName = null;
		 organizationDTO.phoneNumber = null;
		 organizationDTO.alternateEmail = null;
		 organizationDTO.alternatePhoneNumber = null;
		 organizationDTO.isActive=false;
		 organizationDTO.isEmailVerified=false;
		 organizationDTO.packageId=null;
		 organizationDTO.packageName=null;
		 organizationDTO.slabRange=null;
		 organizationDTO.slabId=null;
		 organizationDTO.self=null;
		 organizationDTO.subscriptionId=null;
		 }
}
