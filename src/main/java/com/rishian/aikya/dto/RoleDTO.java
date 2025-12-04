package com.rishian.aikya.dto;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Component;

import lombok.Data;

@Data
@Component
public class RoleDTO implements Serializable {

	private Long id;

	private String name;

	private boolean deleted;

	private boolean preNotification;

	private boolean contentCreator;

	private String description;

	private List<Long> pathIds;

	private List<Long> locationIds;

	private Long organizationId;

	private Long createdBy;

	private Long modifiedBy;

	private LocalDateTime createdDate;

	private LocalDateTime modifiedDate;
	private List<Long> screenIds;
	
	public void clearUnwantedCollections(RoleDTO roleDTO) {
		// No collections to clear in RoleDTO as of now
		roleDTO.id = null;
		roleDTO.organizationId = null;
		roleDTO.createdBy = null;
		roleDTO.modifiedBy = null;
		roleDTO.createdDate = null;
		roleDTO.modifiedDate = null;
		roleDTO.name = null;
		roleDTO.deleted = false;
		roleDTO.preNotification = false;
		roleDTO.contentCreator = false;
		roleDTO.description = null;
		if (roleDTO.pathIds != null) this.pathIds=null;
		if (roleDTO.locationIds != null) this.locationIds=null;
		if (roleDTO.screenIds != null) this.screenIds=null;
	}
	
}
