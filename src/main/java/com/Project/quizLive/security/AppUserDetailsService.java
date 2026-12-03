package com.Project.quizLive.security;

import com.Project.quizLive.repository.UserRepository;
import com.Project.quizLive.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AppUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // UsernameNotFoundException (not a custom exception) lets Spring Security hide it behind
        // the generic "bad credentials" response, so login does not reveal which emails exist.
        return userRepository
            .findByEmail(AuthService.normalizeEmail(username))
            .map(AppUserDetails::new)
            .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }
}
