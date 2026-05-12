package com.cts.authservice.service;

import com.cts.authservice.model.Users;
import com.cts.authservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MyUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {

        log.debug("Loading user details for: {}", username);

        // 1. Find our User entity from DB
        Users user = userRepository.findByUsername(username)
                .orElseThrow(() -> {
                            log.warn("User not found during authentication: {}", username);
                            return new UsernameNotFoundException("User not found: " + username);
                        }
                );

        // 2. Convert our Role entities → Spring Security authorities
        List<SimpleGrantedAuthority> authorities = user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName().name()))
                .toList();

        log.debug("User loaded: {} with authorities: {}", username, authorities);

        // 3. Return Spring's UserDetails object
        //    Spring will compare the password hash automatically using BCryptPasswordEncoder
        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getUsername())
                .password(user.getPassword())
                .authorities(authorities)
                .build();
    }
}
