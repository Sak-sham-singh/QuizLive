package com.Project.quizLive.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.Project.quizLive.entity.Role;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AdminBootstrap bootstrap(String email, String password) {
        return new AdminBootstrap(userRepository, passwordEncoder, email, password, "Head Admin");
    }

    @Test
    void createsFirstAdminWhenNoneExists() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);
        when(userRepository.existsByEmail("boss@school.test")).thenReturn(false);
        when(passwordEncoder.encode("supersecret")).thenReturn("hashed");

        bootstrap("  Boss@School.test ", "supersecret").run(null);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("boss@school.test");
        assertThat(saved.getValue().getPassword()).isEqualTo("hashed");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.ADMIN);
        assertThat(saved.getValue().getName()).isEqualTo("Head Admin");
    }

    @Test
    void doesNothingWhenAnAdminAlreadyExists() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(true);

        bootstrap("boss@school.test", "supersecret").run(null);

        verify(userRepository, never()).save(any());
    }

    @Test
    void doesNothingWhenNotConfigured() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);

        bootstrap("", "").run(null);

        verify(userRepository, never()).save(any());
    }

    @Test
    void refusesShortPassword() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);

        bootstrap("boss@school.test", "short").run(null);

        verify(userRepository, never()).save(any());
    }

    @Test
    void neverPromotesAnExistingAccount() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);
        when(userRepository.existsByEmail("boss@school.test")).thenReturn(true);

        bootstrap("boss@school.test", "supersecret").run(null);

        verify(userRepository, never()).save(any());
    }
}
