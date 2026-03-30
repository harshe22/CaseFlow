package com.caseflow.iam.service;

import com.caseflow.iam.dto.*;
import com.caseflow.iam.entity.User;
import com.caseflow.iam.exception.DuplicateEmailException;
import com.caseflow.iam.exception.InvalidCredentialsException;
import com.caseflow.iam.exception.UserNotFoundException;
import com.caseflow.iam.repository.UserRepository;
import com.caseflow.iam.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private AuditLogService auditLogService;

    @InjectMocks private UserService userService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .userId(1L).name("Test User").role(User.Role.LITIGANT)
                .email("test@gmail.com").phone("9876543210")
                .password("encoded").status(User.Status.ACTIVE).build();
    }

    @Test
    void registerLitigant_success() {
        UserRequest request = new UserRequest();
        request.setName("Test"); request.setEmail("new@gmail.com");
        request.setPhone("1234567890"); request.setPassword("pass123");
        request.setRole(User.Role.ADMIN);

        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenReturn(testUser);

        UserResponse response = userService.registerLitigant(request);

        assertNotNull(response);
        assertEquals("Test User", response.getName());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void registerLitigant_duplicateEmail_throws() {
        UserRequest request = new UserRequest();
        request.setName("Test"); request.setEmail("test@gmail.com");
        request.setPhone("1234567890"); request.setPassword("pass123");

        when(userRepository.existsByEmail("test@gmail.com")).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> userService.registerLitigant(request));
    }

    @Test
    void getUserById_success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        UserResponse response = userService.getUserById(1L);
        assertEquals(1L, response.getUserId());
    }

    @Test
    void getUserById_notFound_throws() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(UserNotFoundException.class, () -> userService.getUserById(99L));
    }

    @Test
    void getAllUsers_returnsList() {
        when(userRepository.findAll()).thenReturn(List.of(testUser));
        List<UserResponse> result = userService.getAllUsers();
        assertEquals(1, result.size());
    }

    @Test
    void changePassword_wrongOldPassword_throws() {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setEmail("test@gmail.com"); request.setOldPassword("wrong");
        request.setNewPassword("newpass");

        when(userRepository.findByEmail("test@gmail.com")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("wrong", "encoded")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () -> userService.changePassword(request));
    }

    @Test
    void changePassword_success() {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setEmail("test@gmail.com"); request.setOldPassword("correct");
        request.setNewPassword("newpass");

        when(userRepository.findByEmail("test@gmail.com")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("correct", "encoded")).thenReturn(true);
        when(passwordEncoder.encode("newpass")).thenReturn("newencoded");

        String result = userService.changePassword(request);
        assertEquals("Password changed successfully", result);
    }

    @Test
    void updateStatus_success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(userRepository.save(any(User.class))).thenReturn(testUser);

        UserResponse response = userService.updateStatus(1L, User.Status.INACTIVE);
        assertNotNull(response);
    }
}
