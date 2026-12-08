package com.rideiq.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.rideiq.dao.UserDao;
import com.rideiq.model.User;
import com.rideiq.validation.InputSanitizer;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserDao userDao;

    public CustomUserDetailsService(UserDao userDao) {
        this.userDao = userDao;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String normalized = InputSanitizer.normalizeEmail(email);
        User user = userDao.findByEmail(normalized)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid email or password."));
        return new UserPrincipal(user);
    }
}
