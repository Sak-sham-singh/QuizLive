package com.Project.quizLive.service;

import com.Project.quizLive.entity.Role;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.exception.AccessDeniedException;
import com.Project.quizLive.exception.UserNotFoundException;
import com.Project.quizLive.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import com.Project.quizLive.exception.QuizLiveException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final UserRepository userRepository;

    public User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new QuizLiveException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication is required");
        }
        return userRepository.findByEmail(auth.getName()).orElseThrow(() -> new UserNotFoundException("User not found"));
    }

    public User currentUser(Role requiredRole) {
        User user = currentUser();
        if (user.getRole() != requiredRole) {
            throw new AccessDeniedException("Role not allowed for this operation");
        }
        return user;
    }
}
