package com.Project.quizLive.service;

import com.Project.quizLive.dto.AuthResponse;
import com.Project.quizLive.dto.CreateTeacherRequest;
import com.Project.quizLive.dto.LoginRequest;
import com.Project.quizLive.dto.RegisterRequest;
import com.Project.quizLive.dto.UserResponse;
import com.Project.quizLive.entity.Role;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.exception.DuplicateResourceException;
import com.Project.quizLive.exception.QuizLiveException;
import com.Project.quizLive.repository.UserRepository;
import com.Project.quizLive.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final ResponseMapper responseMapper;
    private final CurrentUserService currentUserService;

    @Transactional
    public AuthResponse registerStudent(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException("Email already exists");
        }
        User user = userRepository.save(
            User
                .builder()
                .name(request.name())
                .email(request.email().toLowerCase())
                .password(passwordEncoder.encode(request.password()))
                .role(Role.STUDENT)
                .build()
        );
        String token = jwtService.generateToken(user.getEmail(), user.getRole());
        return new AuthResponse(token, responseMapper.toUserResponse(user));
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        User user = userRepository
            .findByEmail(request.email())
            .orElseThrow(() -> new QuizLiveException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Invalid credentials"));
        String token = jwtService.generateToken(user.getEmail(), user.getRole());
        return new AuthResponse(token, responseMapper.toUserResponse(user));
    }

    @Transactional
    public UserResponse createTeacher(CreateTeacherRequest request) {
        currentUserService.currentUser(Role.ADMIN);
        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException("Email already exists");
        }
        User user = userRepository.save(
            User
                .builder()
                .name(request.name())
                .email(request.email().toLowerCase())
                .password(passwordEncoder.encode(request.password()))
                .role(Role.TEACHER)
                .build()
        );
        return responseMapper.toUserResponse(user);
    }

    public UserResponse me() {
        return responseMapper.toUserResponse(currentUserService.currentUser());
    }
}
