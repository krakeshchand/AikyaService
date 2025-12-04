package com.rishian.aikya.helper;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.rishian.aikya.service.JwtTokenGenerator;
import com.rishian.aikya.service.SessionManagementService;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.SignatureException;
import io.jsonwebtoken.UnsupportedJwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * JWT Authentication Filter that validates tokens and manages user sessions
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    
    @Autowired
    private JwtTokenGenerator jwtTokenGenerator;
    
    @Autowired
    private SessionManagementService sessionManagementService;
    
    @Value("${jwt.secret}")
	private String jwtSecret;
    //private String jwtSecret = "${jwt.secret}"; // Should be injected from properties
    
    private static final String TOKEN_PREFIX = "Bearer ";
    private static final String HEADER_STRING = "Authorization";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, 
                                  FilterChain filterChain) throws ServletException, IOException {
        
        String header = request.getHeader(HEADER_STRING);
        String username = null;
        String authToken = null;
        
        // Extract token from header
        if (header != null && header.startsWith(TOKEN_PREFIX)) {
            authToken = header.replace(TOKEN_PREFIX, "");
            try {
                Claims claims = Jwts.parser().setSigningKey(jwtSecret).parseClaimsJws(authToken).getBody();
                username = claims.getSubject();
                Long employeeId = claims.get("employee", Long.class);
                Long orgId = claims.get("organization", Long.class);
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(claims.getSubject(), orgId);
                SecurityContextHolder.getContext().setAuthentication(auth);
                request.setAttribute("employeeId", employeeId); // For easy access in controllers/services
                request.setAttribute("organizationId", orgId);
            } catch (IllegalArgumentException e) {
                logger.error("An error occurred during getting username from token", e);
            } catch (ExpiredJwtException e) {
                logger.warn("The token is expired and not valid anymore", e);
                handleExpiredToken(response, username);
                return;
            } catch (SignatureException e) {
                logger.error("Authentication Failed. Username or Password not valid.");
            } catch (MalformedJwtException | UnsupportedJwtException e) {
                logger.error("Invalid JWT token", e);
            }
        } else {
            logger.warn("Couldn't find bearer string, will ignore the header");
        }

        // Validate token and session
        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            
            // Check if session is valid
            if (!sessionManagementService.isSessionValid(username)) {
                logger.warn("Session invalid or expired for user: {}", username);
                handleExpiredToken(response, username);
                return;
            }
            
            // Validate token
            if (jwtTokenGenerator.isTokenValid(authToken, username)) {
                
                // Update last activity
                sessionManagementService.updateLastActivity(username);
                
                // Check if token needs refresh (optional - for extending sessions on activity)
                long remainingMinutes = sessionManagementService.getSessionRemainingMinutes(username);
                if (remainingMinutes > 0 && remainingMinutes < 60) { // Refresh if less than 1 hour remaining
                    String refreshedToken = jwtTokenGenerator.refreshToken(authToken, username);
                    if (refreshedToken != null) {
                        response.setHeader("X-Refreshed-Token", refreshedToken);
                        logger.debug("Token refreshed for user: {}", username);
                    }
                }
                
                // Set authentication
                UsernamePasswordAuthenticationToken authentication = 
                    new UsernamePasswordAuthenticationToken(username, null, null);
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
                
            } else {
                logger.warn("Token validation failed for user: {}", username);
                handleExpiredToken(response, username);
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
    
    /**
     * Handle expired or invalid tokens
     */
    private void handleExpiredToken(HttpServletResponse response, String username) throws IOException {
        if (username != null) {
            sessionManagementService.invalidateSession(username);
        }
        
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"Token expired or invalid\",\"message\":\"Please login again\"}");
    }
    
    /**
     * Skip filter for login and other public endpoints
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        String path = request.getRequestURI();
        return path.startsWith("/api/identity/login") || 
               path.startsWith("/api/identity/refresh") ||
               path.startsWith("/api/public/") ||
               path.startsWith("/actuator/health");
    }
}