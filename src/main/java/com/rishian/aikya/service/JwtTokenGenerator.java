package com.rishian.aikya.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.rishian.aikya.dto.EndpointDTO;
import com.rishian.aikya.dto.LoginResponseDTO;
import com.rishian.aikya.dto.MenuDTO;
import com.rishian.aikya.dto.ModuleDTO;
import com.rishian.aikya.dto.OrganizationDTO;
import com.rishian.aikya.dto.ScreenDTO;
import com.rishian.aikya.dto.UsersDTO;
import com.rishian.aikya.helper.JwtTokenHelper;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

@Component
public class JwtTokenGenerator {
	
	private static final Logger log = LoggerFactory.getLogger(JwtTokenGenerator.class);
	
	@Value("${gateway.base-url}")
	private String baseUrl;
	
	@Value("${aggregations.userName}")
	private  String aggregationsUsername;
	
	@Value("${aggregations.password}")
	private  String aggregationsPassword;
	
	@Value("${uers.userName}")
	private  String usersUsername;
	
	@Value("${users.password}")
	private  String usersPassword;
	
	@Value("${appowner.userName}")
	private  String appownerUsername;
	
	@Value("${appowner.password}")
	private  String appownerPassword;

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

	//Date expiration = new Date(System.currentTimeMillis() + (365L * 24 * 60 * 60 * 1000 * 10)); 
	// Enhanced: Configure session timeout (12 hours in milliseconds)
	@Value("${jwt.session.timeout.hours:0.5}")
	private double sessionTimeoutHours;
	
	@Autowired
	private SessionManagementService sessionManagementService;

	@Value("${jwt.secret}")
	private String secret;
	
	@Autowired
	private JwtTokenHelper helper;
	
	public String generateToken(UsersDTO userDTO, String username) throws JsonMappingException, JsonProcessingException {

	    List<MenuDTO> menuDTOs = new ArrayList<>();
	    String user = username;

	    LoginResponseDTO loginResponse = JwtTokenHelper.extractLoginResponseDTO();
	    Long organizationId = 0L;
	    long roleId = userDTO.getRole().getId();
	    Long employeeId = userDTO.getEmployeeId();
	    Long resourceId = (employeeId == null) ? userDTO.getClientResourceId() : null;

	    if (loginResponse != null) {
	        organizationId = loginResponse.getOrganizationId();
	    }

	    List<ModuleDTO> moduleDTOs = JwtTokenHelper.getModules(aggregationBaseUrl, getAllModulesUrl, aggregationsUsername, aggregationsPassword);

	    if (roleId == 1) {
	        // Admin - only first module's menus
	        menuDTOs = moduleDTOs.stream()
	                .filter(module -> module.getId() <= 1)
	                .flatMap(module -> module.getMenuDTOs().stream())
	                .collect(Collectors.toList());

	    } else {
	        OrganizationDTO organizationDTO = JwtTokenHelper.getOrganization(aggregationBaseUrl, getOrgByIdUrl, userDTO.getOrganizationId(), aggregationsUsername, aggregationsPassword);

	        moduleDTOs = moduleDTOs.stream()
	                .filter(module -> organizationDTO.getModuleIds().contains(module.getId()))
	                .collect(Collectors.toList());

	        if (roleId == 2) {
	            menuDTOs = moduleDTOs.stream()
	                    .flatMap(module -> module.getMenuDTOs().stream())
	                    .collect(Collectors.toList());
	        } else {
	            menuDTOs = moduleDTOs.stream()
	                    .flatMap(module -> module.getMenuDTOs().stream())
	                    .filter(menu -> menu.getScreenDTOs().stream()
	                            .anyMatch(screen -> userDTO.getRole().getScreenIds().contains(screen.getId())))
	                    .collect(Collectors.toList());
	        }
	    }

	    ScreenDTO screenDTO = JwtTokenHelper.getProfileScreen(aggregationBaseUrl, getByScreenPath, aggregationsUsername, aggregationsPassword);
	    List<Long> profileEndpoints = screenDTO.getEndpoints().stream().map(EndpointDTO::getId).collect(Collectors.toList());

	    List<EndpointDTO> allEndpoints = JwtTokenHelper.getAllEndpoints(aggregationBaseUrl, "endpoints/all", aggregationsUsername, aggregationsPassword);

	    List<String> urlNames = new ArrayList<>();
	    if (roleId == 1) {
	        urlNames.add("/api/settings/one/{id}");
	        urlNames.add("/api/settings/update/{id}");
	    }

	    Set<Long> endpointIds = JwtTokenHelper.collectAllEndpointIds(menuDTOs, urlNames, allEndpoints, profileEndpoints, roleId == 1);

	    Instant instant = JwtTokenHelper.toInstant(userDTO.getLastPasswordModifiedDate());
	    
	    // Enhanced: Calculate session expiration time (12 hours from now)
	    long sessionTimeoutMs = (long)(sessionTimeoutHours * 60 * 60 * 1000); // Convert hours to milliseconds
	    Date sessionExpiration = new Date(System.currentTimeMillis() + sessionTimeoutMs);

	    Claims claims = Jwts.claims().setSubject(user);
	    claims.put("organization", organizationId);

	    if (employeeId != null) {
	        claims.put("employee", employeeId);
	    } else if (resourceId != null) {
	        claims.put("resource", resourceId);
	    }

	    claims.put("roleId", roleId);
	    claims.put("passwordLastChanged", Date.from(instant));
	    claims.put("urls", endpointIds);

	    //return doGenerateToken(claims, user);
	    //Enhanced: Add session tracking claims
	    claims.put("sessionStart", new Date());
	    claims.put("lastActivity", new Date());
	    
	    String token = doGenerateToken(claims, user, sessionExpiration);
	    
	    // Enhanced: Store session information for tracking
	    sessionManagementService.createSession(user, token, sessionExpiration);
	    
	    return token;
	}
	
	/**
	 * Generates a JWT (JSON Web Token) using the provided claims and username.
	 * <p>
	 * The token includes:
	 *     <li>Custom claims (e.g., organization, employee/resource ID, allowed URLs, password timestamp)</li>
	 *     <li>The username as the token subject</li>
	 *     <li>The issued timestamp</li>
	 *     <li>An expiration timestamp</li>
	 * The token is signed using the HS256 algorithm with a predefined secret key.
	 * This method is typically called during user authentication to issue a token
	 * that will be used for subsequent authorization of protected resources.
	 */
	
	private String doGenerateToken(Map<String, Object> claims, String username, Date expiration) {
		log.info("Generating token with secret: {}", secret);
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(username)
                .setIssuedAt(new Date(System.currentTimeMillis()))
				.setExpiration(expiration) // Enhanced: Use session-based expiration
                .signWith(SignatureAlgorithm.HS256, secret).compact();
    }
	
	/**
	 * Refreshes the token if user is active and session hasn't expired
	 */
	public String refreshToken(String token, String username) {
	    if (sessionManagementService.isSessionValid(username)) {
	        // Update last activity
	        sessionManagementService.updateLastActivity(username);
	        
	        // Generate new token with extended expiration
	        long sessionTimeoutMs = (long)(sessionTimeoutHours * 60 * 60 * 1000);
	        Date newExpiration = new Date(System.currentTimeMillis() + sessionTimeoutMs);
	        
	        Claims claims = Jwts.parser().setSigningKey(secret).parseClaimsJws(token).getBody();
	        claims.put("lastActivity", new Date());
	        
	        String newToken = doGenerateToken(claims, username, newExpiration);
	        sessionManagementService.updateSession(username, newToken, newExpiration);
	        
	        return newToken;
	    }
	    return null; // Session expired or invalid
	}
	
	/**
	 * Validates if the token is still valid based on session management
	 */
	public boolean isTokenValid(String token, String username) {
	    try {
	        Claims claims = Jwts.parser().setSigningKey(secret).parseClaimsJws(token).getBody();
	        
	        // Check JWT expiration
	        if (claims.getExpiration().before(new Date())) {
	            sessionManagementService.invalidateSession(username);
	            return false;
	        }
	        
	        // Check session validity
	        return sessionManagementService.isSessionValid(username);
	        
	    } catch (Exception e) {
	        sessionManagementService.invalidateSession(username);
	        return false;
	    }
	}

	public String generatePreAuthToken(String username) {
	    Map<String, Object> claims = new HashMap<>();
	    claims.put("type", "PRE_AUTH_MFA");
	    // We store the secret in the token (encrypted ideally) or just rely on the username 
	    // to fetch it again during verification. For simplicity, let's just use username.
	    
	    return Jwts.builder()
	            .setClaims(claims)
	            .setSubject(username)
	            .setIssuedAt(new Date())
	            .setExpiration(new Date(System.currentTimeMillis() + 15 * 60 * 1000)) // 15 mins
	            .signWith(SignatureAlgorithm.HS256, this.secret)
	            .compact();
	}
	
	// In JwtTokenGenerator.java

	public boolean validatePreAuthToken(String token) {
	    try {
	        Claims claims = Jwts.parser().setSigningKey(secret).parseClaimsJws(token).getBody();
	        // Check if token is not expired AND is specifically a PRE_AUTH_MFA type
	        boolean isNotExpired = !claims.getExpiration().before(new Date());
	        boolean isCorrectType = "PRE_AUTH_MFA".equals(claims.get("type"));
	        return isNotExpired && isCorrectType;
	    } catch (Exception e) {
	        log.error("Invalid Pre-Auth Token", e);
	        return false;
	    }
	}

	public String getUsernameFromToken(String token) {
	    try {
	        return Jwts.parser().setSigningKey(secret).parseClaimsJws(token).getBody().getSubject();
	    } catch (Exception e) {
	        log.error("Could not extract username", e);
	        return null;
	    }
	}
}
