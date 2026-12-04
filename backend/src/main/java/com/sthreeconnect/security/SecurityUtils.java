package com.sthreeconnect.security;

import com.sthreeconnect.entity.User;
import com.sthreeconnect.exception.ApiException;
import com.sthreeconnect.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SecurityUtils {

    private final UserRepository userRepository;

    public SecurityUtils(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public CustomUserDetails getCurrentUserDetails() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof CustomUserDetails details)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return details;
    }

    public User getCurrentUser() {
        CustomUserDetails details = getCurrentUserDetails();
        return userRepository.findById(details.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User session is invalid"));
    }

    public User getCurrentUserOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof CustomUserDetails details)) {
            return null;
        }
        return userRepository.findById(details.getId()).orElse(null);
    }
}
