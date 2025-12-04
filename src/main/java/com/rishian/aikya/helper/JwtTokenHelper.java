package com.rishian.aikya.helper;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.rishian.aikya.util.TransformationUtil;
import com.rishian.aikya.dto.EndpointDTO;
import com.rishian.aikya.dto.LoginResponseDTO;
import com.rishian.aikya.dto.MenuDTO;
import com.rishian.aikya.dto.ModuleDTO;
import com.rishian.aikya.dto.OrganizationDTO;
import com.rishian.aikya.dto.ScreenDTO;

@Component
public class JwtTokenHelper {

	@Value("${gateway.base-url}")
	private String baseUrl;

	@Value("${aggregations.userName}")
	private String aggregationsUsername;

	@Value("${aggregations.password}")
	private String aggregationsPassword;

	@Value("${uers.userName}")
	private String usersUsername;

	@Value("${users.password}")
	private String usersPassword;

	@Value("${appowner.userName}")
	private String appownerUsername;

	@Value("${appowner.password}")
	private String appownerPassword;

	@Value("${loginResponse.getUser}")
	private String getUserBynameUrl;

	@Value("${employees.getById}")
	private String getEmployeeByIdUrl;

	@Value("${organizations.getById}")
	private String getOrgByIdUrl;

	@Value("${modules.getAll}")
	private String getAllModulesUrl;

	@Value("${aggregation-base-url}")
	private String aggregationBaseUrl;

	@Value("${users-base-url}")
	private String UsersBaseUrl;

	@Value("${users.getUserData}")
	private String getUserDataUrl;

	@Value("${screens.getByPath}")
	private String getByScreenPath;

	@Value("${appowner-base-url}")
	private String appOwnerBaseUrl;

	Date expiration = new Date(System.currentTimeMillis() + (365L * 24 * 60 * 60 * 1000 * 10));

	@Value("${jwt.secret}")
	private String secret;

	public static LoginResponseDTO extractLoginResponseDTO() {
		SecurityContext context = SecurityContextHolder.getContext();
		Authentication authentication = context.getAuthentication();
		if (authentication != null && authentication.getPrincipal() instanceof LoginResponseDTO) {
			return (LoginResponseDTO) authentication.getPrincipal();
		}
		return null;
	}

	public static List<ModuleDTO> getModules(String aggregationBaseUrl, String getAllModulesUrl,
			String aggregationsUsername, String aggregationsPassword) {
		String modulesUrl = aggregationBaseUrl + getAllModulesUrl;
		return (List<ModuleDTO>) TransformationUtil.getCollectionFromUrl(ModuleDTO.class, modulesUrl,
				aggregationsUsername, aggregationsPassword);
	}

	public static OrganizationDTO getOrganization(String aggregationBaseUrl, String getOrgByIdUrl, Long orgId,
			String aggregationsUsername, String aggregationsPassword) {
		String orgUrl = aggregationBaseUrl + getOrgByIdUrl.replace("{id}", orgId.toString());
		return TransformationUtil.getFromUrl(OrganizationDTO.class, orgUrl, aggregationsUsername, aggregationsPassword);
	}

	public static ScreenDTO getProfileScreen(String aggregationBaseUrl, String screenUrl, String aggregationsUsername,
			String aggregationsPassword) {
		return TransformationUtil.getFromUrl(ScreenDTO.class, aggregationBaseUrl + screenUrl, aggregationsUsername,
				aggregationsPassword);
	}

	public static List<EndpointDTO> getAllEndpoints(String aggregationBaseUrl, String endpointUrl,
			String aggregationsUsername, String aggregationsPassword) {
		return (List<EndpointDTO>) TransformationUtil.getCollectionFromUrl(EndpointDTO.class,
				aggregationBaseUrl + endpointUrl, aggregationsUsername, aggregationsPassword);
	}

	public static Set<Long> collectAllEndpointIds(List<MenuDTO> menuDTOs, List<String> urlNames,
			List<EndpointDTO> allEndpoints, List<Long> profileEndpoints, boolean isAdmin) {
		List<Long> urls = menuDTOs.stream().flatMap(menu -> menu.getScreenDTOs().stream())
				.flatMap(screen -> screen.getEndpoints().stream()).map(EndpointDTO::getId).collect(Collectors.toList());

		if (isAdmin) {
			Map<String, Long> endpointMap = allEndpoints.stream()
					.collect(Collectors.toMap(EndpointDTO::getUrl, EndpointDTO::getId));
			List<Long> urlIds = urlNames.stream().map(endpointMap::get).filter(Objects::nonNull)
					.collect(Collectors.toList());
			urls.addAll(urlIds);
		}

		urls.addAll(profileEndpoints);
		return new LinkedHashSet<>(urls); // remove duplicates
	}

	public static Instant toInstant(LocalDateTime dateTime) {
		return dateTime.atZone(ZoneId.systemDefault()).toInstant();
	}
}
