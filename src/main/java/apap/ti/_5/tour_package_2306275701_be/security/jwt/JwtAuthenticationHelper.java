package apap.ti._5.tour_package_2306275701_be.security.jwt;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Helper class untuk extract informasi user dari JWT token
 * yang ada di request header atau dari Spring Security Authentication
 */
@Component
public class JwtAuthenticationHelper {

    @Autowired
    private JwtUtils jwtUtils;

    /**
     * Extract JWT token dari Authorization header
     */
    public String extractTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    /**
     * Extract JWT token dari Authorization header string
     */
    public String extractTokenFromHeader(String authorizationHeader) {
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            return authorizationHeader.substring(7);
        }
        return null;
    }

    /**
     * Get user ID dari token
     */
    public String getUserId(String token) {
        return jwtUtils.getIdFromJwtToken(token);
    }

    /**
     * Get username dari token
     */
    public String getUsername(String token) {
        return jwtUtils.getUserNameFromJwtToken(token);
    }

    /**
     * Get email dari token
     */
    public String getEmail(String token) {
        return jwtUtils.getEmailFromJwtToken(token);
    }

    /**
     * Get name dari token
     */
    public String getName(String token) {
        return jwtUtils.getNameFromJwtToken(token);
    }

    /**
     * Get role dari token
     */
    public String getRole(String token) {
        return jwtUtils.getRoleFromJwtToken(token);
    }

    /**
     * Validate apakah token valid
     */
    public boolean isTokenValid(String token) {
        return jwtUtils.validateJwtToken(token);
    }

    /**
     * Get user ID dari HttpServletRequest
     */
    public String getUserIdFromRequest(HttpServletRequest request) {
        String token = extractTokenFromRequest(request);
        return token != null ? getUserId(token) : null;
    }

    /**
     * Get username dari HttpServletRequest
     */
    public String getUsernameFromRequest(HttpServletRequest request) {
        String token = extractTokenFromRequest(request);
        return token != null ? getUsername(token) : null;
    }

    /**
     * Get role dari HttpServletRequest
     */
    public String getRoleFromRequest(HttpServletRequest request) {
        String token = extractTokenFromRequest(request);
        return token != null ? getRole(token) : null;
    }

    /**
     * Check apakah user memiliki role tertentu
     */
    public boolean hasRole(String token, String requiredRole) {
        String userRole = getRole(token);
        return userRole != null && userRole.equals(requiredRole);
    }

    /**
     * Check apakah user adalah owner dari resource (berdasarkan userId)
     */
    public boolean isOwner(String token, String resourceUserId) {
        String userId = getUserId(token);
        return userId != null && userId.equals(resourceUserId);
    }

    /**
     * Check apakah user adalah Superadmin
     */
    public boolean isSuperadmin(String token) {
        return hasRole(token, "Superadmin");
    }

     public boolean isTourVendor(String token) {
        return hasRole(token, "Tour Package Vendor");
    }

    /**
     * Check apakah user adalah Customer
     */
    public boolean isCustomer(String token) {
        return hasRole(token, "Customer");
    }

    // ===== Methods untuk Spring Security Authentication =====

    /**
     * Get user ID dari Spring Security Authentication
     * Authentication details berisi Map dengan userId dan role yang di-set oleh AuthTokenFilter
     */
    @SuppressWarnings("unchecked")
    public String getUserId(Authentication authentication) {
        if (authentication != null && authentication.getDetails() instanceof java.util.Map) {
            java.util.Map<String, String> details = (java.util.Map<String, String>) authentication.getDetails();
            return details.get("userId");
        }
        return null;
    }

    /**
     * Get role dari Spring Security Authentication
     */
    @SuppressWarnings("unchecked")
    public String getRole(Authentication authentication) {
        // Try from authorities first
        if (authentication != null && authentication.getAuthorities() != null 
            && !authentication.getAuthorities().isEmpty()) {
            return authentication.getAuthorities().iterator().next().getAuthority();
        }
        // Fallback to details
        if (authentication != null && authentication.getDetails() instanceof java.util.Map) {
            java.util.Map<String, String> details = (java.util.Map<String, String>) authentication.getDetails();
            return details.get("role");
        }
        return null;
    }

    /**
     * Get username dari Spring Security Authentication
     */
    public String getUsername(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof UserDetails) {
            return ((UserDetails) authentication.getPrincipal()).getUsername();
        }
        return authentication != null ? authentication.getName() : null;
    }
}
