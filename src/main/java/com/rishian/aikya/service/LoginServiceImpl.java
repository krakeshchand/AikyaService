package com.rishian.aikya.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.rishian.aikya.dto.ClientResourceDTO;
import com.rishian.aikya.dto.LocationDTO;
import com.rishian.aikya.dto.LoginResponseDTO;
import com.rishian.aikya.dto.LoginUserDTO;
import com.rishian.aikya.dto.MenuDTO;
import com.rishian.aikya.dto.ModuleDTO;
import com.rishian.aikya.dto.OrganizationDTO;
import com.rishian.aikya.dto.ScreenDTO;
import com.rishian.aikya.dto.UsersDTO;
import com.rishian.aikya.exceptions.GlobalException;
import com.rishian.aikya.util.TransformationUtil;

@Service
public class LoginServiceImpl implements ILoginService {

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

	@Value("${users.getByEmployeeId}")
	private String getUserByEmployeeId;

	@Value("${users.getByResourceId}")
	private String getUserByResourceId;

	@Value("${employees.getById}")
	private String getEmployeeByIdUrl;

	@Value("${organizations.getById}")
	private String getOrgByIdUrl;

	@Value("${clientresource.getByEmail}")
	private String getResourceByEmail;

	// URL to get Modules from aggregation
	@Value("${modules.getAll}")
	private String getAllModulesUrl;

	// URL to get Modules from appowner
	@Value("${module.getAll}")
	private String getAllModuleUrl;

	@Value("${aggregation-base-url}")
	private String aggregationBaseUrl;

	@Value("${users-base-url}")
	private String UsersBaseUrl;

	@Value("${users.getUserData}")
	private String getUserDataUrl;

	@Value("${locations.getHeadOffice}")
	private String getLocationHeadOfficeUrl;

	@Value("${employees.getByEmail}")
	private String getEmployeeByEmail;

	@Value("${locations.getHeadOffice}")
	private String getLocationUrl;

	@Value("${appowner-base-url}")
	private String appOwnerBaseUrl;

	@Value("${locations.getById}")
	private String getLocationByIdUrl;

	@Value("${subscriptions.getByOrganization}")
	private String getActiveSubscription;

	@Value("${clientresource.getById}")
	private String getclientResourceByIdUrl;

	@Autowired
	private JwtTokenGenerator jwtUtility;

	private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	@Override
	public LoginResponseDTO userLogin(LoginUserDTO loginUserDto) throws JsonMappingException, JsonProcessingException {
		String username = loginUserDto.getUsername().toLowerCase();

		// 4. Fetch User Details
		UsersDTO userDTO = fetchUserContext(username);
		if (userDTO == null) {
			throw new GlobalException("User not Found with this email " + username);
		}

		if (userDTO.isDeleted()) {
			throw new GlobalException("User account is deleted");
		}
		if (userDTO.isLocked()) {
			throw new GlobalException("User account is locked");
		}

		// 5. Password Validation
		if (!passwordEncoder.matches(loginUserDto.getPassword(), userDTO.getPassword()) && userDTO.getRoleId() != 1) {
			handleFailedLoginAttempt(userDTO, userDTO.getId());
		} else if (!passwordEncoder.matches(loginUserDto.getPassword(), userDTO.getPassword())
				&& userDTO.getRoleId() == 1) {
			throw new GlobalException("Invalid Password !");
		}

		// CASE A: MFA IS ENABLED
		// If enabled, we STOP here. We return a flag telling the frontend to ask for
		// the code.
		if (userDTO.isMfaEnabled()) {
			LoginResponseDTO mfaResponse = new LoginResponseDTO();
			mfaResponse.setMfaEnabled(true); // Frontend sees this and shows "Enter OTP" screen

			// Generate a temporary "PRE_AUTH" token.
			// No secret needed here, we just sign it with our App Secret to verify identity
			// later.
			String tempToken = jwtUtility.generatePreAuthToken(username);
			mfaResponse.setTempToken(tempToken);

			return mfaResponse; // <-- RETURN IMMEDIATELY. Do not generate full token yet.
		} else {
			LoginResponseDTO mfaResponse = new LoginResponseDTO();
			mfaResponse.setMfaSetupRequired(true); // Tell frontend to go to Setup Screen

			// Generate Pre-Auth token (Allows access to /mfa/setup and /mfa/enable)
			String tempToken = jwtUtility.generatePreAuthToken(username);
			mfaResponse.setTempToken(tempToken);

			return mfaResponse;
		}
	}

	/**
	 * Shared logic for generating the token and menus after Authentication
	 * (Password or MFA) is successful.
	 */
	private LoginResponseDTO performPostAuthenticationLogic(UsersDTO userDTO, 
			ClientResourceDTO clientResourceDTO, Long organizationId, Long locationId, String username)
			throws JsonMappingException, JsonProcessingException {
		LoginResponseDTO loginResponseDTO = new LoginResponseDTO();

		if (!(userDTO.getRoleId() == 1 || userDTO.getRoleId() == 2)) {
			userDTO.setCounter(0); // Reset login attempts on successful login
			updateUser(userDTO);
		}

		
		populateLoginResponseDTO(loginResponseDTO, userDTO, clientResourceDTO, organizationId, locationId);

		final String token = jwtUtility.generateToken(userDTO, username);
		loginResponseDTO.setToken(token);

		return loginResponseDTO;
	}

	@Override
	public LoginResponseDTO finishLogin(UsersDTO userDTO) throws JsonMappingException, JsonProcessingException {
		// We need to re-fetch the basic details to ensure we have the Organization and Location IDs
		// which are not always fully populated in the UsersDTO object alone.

		String username = userDTO.getUsername();

		ClientResourceDTO clientResourceDTO = null;

		Long organizationId;
		Long locationId = null;

		// Delegate to the shared logic method used by standard login
		return performPostAuthenticationLogic(userDTO, clientResourceDTO, userDTO.getOrganizationId(), locationId,
				username);
	}

	private void handleFailedLoginAttempt(UsersDTO userDTO, Long userId) throws JsonProcessingException {
		int currentCounter = userDTO.getCounter();
		userDTO.setCounter(currentCounter + 1);

		OrganizationDTO dto = TransformationUtil.getFromUrl(OrganizationDTO.class,
				aggregationBaseUrl + getOrgByIdUrl.replace("{id}", userId.toString()), aggregationsUsername,
				aggregationsPassword);
		int maxAllowedAttempts = dto.getMaxNoOfAllowedLoginAttempts();
		if (userDTO.getRoleId() == 2) {
			throw new GlobalException("invalid password !.");

		}
		if (userDTO.getCounter() >= maxAllowedAttempts) {
			if (userDTO.getRoleId() != 1 && userDTO.getRoleId() != 2) {
				userDTO.setLocked(true);
				updateUser(userDTO);
				throw new GlobalException("Exceeds max login Attempts, your account has been locked");
			}

		} else {
			updateUser(userDTO);
			throw new GlobalException(
					"Invalid Password !." + (maxAllowedAttempts - userDTO.getCounter()) + " attempts remaining");
		}
	}

	private void populateLoginResponseDTO(LoginResponseDTO loginResponseDTO, UsersDTO userDTO, 
			ClientResourceDTO clientResourceDTO, Long organizationId, Long locationId) throws JsonProcessingException {

		if (userDTO.getRole().getId() == 1) {
				loginResponseDTO.setUsername(loginResponseDTO.getEmail());
				loginResponseDTO.setEmail(loginResponseDTO.getEmail());
		} else {
			OrganizationDTO organizationDTO = TransformationUtil.getFromUrl(OrganizationDTO.class,
					aggregationBaseUrl + getOrgByIdUrl.replace("{id}", organizationId.toString()), aggregationsUsername,
					aggregationsPassword);
			loginResponseDTO.setOrganizationId(organizationDTO.getId());
			loginResponseDTO.setOrganizationName(organizationDTO.getName());
			loginResponseDTO.setLogo(organizationDTO.getLogo());
			loginResponseDTO.setEmployeeId(userDTO.getEmployeeId());
			loginResponseDTO.setContentCreator(userDTO.getRole().isContentCreator());
			loginResponseDTO.setPreNotification(userDTO.getRole().isPreNotification());
			loginResponseDTO.setAllowedLocations(userDTO.getRole().getLocationIds());
			loginResponseDTO.setLocationId(locationId);
			loginResponseDTO.setMfaEnabled(userDTO.isMfaEnabled());

			if (userDTO.getRole().getId() == 2) {
				loginResponseDTO.setAnnouncement(true);
				loginResponseDTO.setPendingActions(true);
				loginResponseDTO.setTodayCelebrations(true);
				loginResponseDTO.setUpcomingCelebrations(true);
				loginResponseDTO.setUpcomingHolidays(true);
				loginResponseDTO.setLeavebalance(true);
				loginResponseDTO.setTodayLeaves(true);
				loginResponseDTO.setUpcomingLeaves(true);
				loginResponseDTO.setProfileEditable(true);
				loginResponseDTO.setAllowedLocations(null);
			}
		}
	}

	private void setDashboardFlags(LoginResponseDTO loginResponseDTO, List<MenuDTO> menuDTOs) {
		Optional<MenuDTO> dashboardMenu = menuDTOs.stream().filter(MenuDTO::isDashboard).findAny();
		dashboardMenu.ifPresent(menuDTO -> menuDTO.getScreenDTOs().forEach(screen -> {
			if (screen.getPath() != null) {
				switch (screen.getPath()) {
				case "/announcemetsDashboard" -> loginResponseDTO.setAnnouncement(true);
				case "/pendingActionsDashboard" -> loginResponseDTO.setPendingActions(true);
				case "/todayCelebrationsDashboard" -> loginResponseDTO.setTodayCelebrations(true);
				case "/upcomingCelebrationsDashboard" -> loginResponseDTO.setUpcomingCelebrations(true);
				case "/upcomingHolidaysDashboard" -> loginResponseDTO.setUpcomingHolidays(true);
				case "/leavebalanceDashboard" -> loginResponseDTO.setLeavebalance(true);
				case "/todayLeavesDashboard" -> loginResponseDTO.setTodayLeaves(true);
				case "/upcomingLeavesDashboard" -> loginResponseDTO.setUpcomingLeaves(true);
				}
			}
		}));
		if (dashboardMenu.isPresent()) {
			menuDTOs.remove(dashboardMenu.get());
		}
	}

	private List<MenuDTO> mergeSameMenus(List<MenuDTO> menuDTOs) {
		Map<String, List<MenuDTO>> menuMap = menuDTOs.stream()
				.collect(Collectors.groupingBy(MenuDTO::getName, LinkedHashMap::new, Collectors.toList()));

		List<MenuDTO> mergedMenus = new ArrayList<>();

		menuMap.forEach((name, menus) -> {
			if (menus.size() > 1) {
				MenuDTO mergedMenu = menus.get(0);
				List<ScreenDTO> allScreens = menus.stream().flatMap(menu -> menu.getScreenDTOs().stream()).distinct()
						.sorted(Comparator.comparingLong(ScreenDTO::getId)).collect(Collectors.toList());
				mergedMenu.setScreenDTOs(allScreens);
				mergedMenus.add(mergedMenu);
			} else {
				mergedMenus.addAll(menus);
			}
		});

		return mergedMenus.stream().filter(menu -> !menu.getScreenDTOs().isEmpty()).collect(Collectors.toList());
	}

	private void updateUser(UsersDTO userDTO) {
		try {
			WebClient webClient = WebClient.builder().baseUrl(UsersBaseUrl)
					.defaultHeaders(postheaders -> postheaders.setBasicAuth(usersUsername, usersPassword)).build();
			String url = UsersBaseUrl + "users/" + userDTO.getOrganizationId() + "/update/" + userDTO.getId();
			webClient.put().uri(url).body(BodyInserters.fromValue(userDTO)).retrieve().bodyToMono(Object.class).block();
		} catch (Exception e) {
			throw new GlobalException(e.getMessage());
		}
	}

	// FETCH USER CONTEXT IMPLEMENTATION
	@Override
	public UsersDTO fetchUserContext(String username) {

		String userUrl = UsersBaseUrl;
		if (username != null) {
			userUrl += getUserByEmployeeId.replace("{username}", username);
		} else {
			return null;
		}
		UsersDTO usersDTO = TransformationUtil.getFromUrl(UsersDTO.class, userUrl, usersUsername, usersPassword);		
		ClientResourceDTO clientResourceDTO = null;
		Long organizationId;
		if (usersDTO != null) {
			organizationId = usersDTO.getOrganizationId();
		} else {
			organizationId = clientResourceDTO.getOrganizationId();
		}

		return usersDTO;
	}

	// --- NEW METHOD: ENABLE MFA ---
	// This saves the secret and status to the remote Users Microservice
	@Override
	public void enableUserMfa(String username, String secret) {
		// 1. Fetch current user state
		UsersDTO userDTO = fetchUserContext(username);

		if (userDTO != null) {
			// 2. Update local object
			userDTO.setMfaEnabled(true);
			userDTO.setMfaSecret(secret);

			// 3. Persist to DB using the existing updateUser method
			updateUser(userDTO);
		} else {
			throw new GlobalException("User not found while enabling MFA");
		}
	}
}