package com.shipay.user_api.service;

import com.shipay.user_api.domain.entity.Role;
import com.shipay.user_api.domain.entity.User;
import com.shipay.user_api.dto.PagedResponse;
import com.shipay.user_api.dto.UserCreateRequest;
import com.shipay.user_api.dto.UserResponse;
import com.shipay.user_api.exception.EmailAlreadyExistsException;
import com.shipay.user_api.exception.RoleNotFoundException;
import com.shipay.user_api.repository.RoleRepository;
import com.shipay.user_api.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UserService userService;

    private Role role;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, roleRepository, passwordEncoder);
        role = Role.builder().id(1L).description("USER").build();
    }

    @Test
    void createUser_withProvidedPassword_shouldHashAndPersistIt() {
        UserCreateRequest request = new UserCreateRequest("John Doe", "john@example.com", 1L, "MyP@ssw0rd");

        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("MyP@ssw0rd")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            user.setCreatedAt(LocalDate.now());
            return user;
        });

        UserResponse response = userService.createUser(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("John Doe");
        assertThat(response.email()).isEqualTo("john@example.com");
        assertThat(response.role().id()).isEqualTo(1L);
        assertThat(response.generatedPassword()).isNull();

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getPassword()).isEqualTo("hashed-password");
    }

    @Test
    void createUser_withoutPassword_shouldGenerateAndReturnOneTimePassword() {
        UserCreateRequest request = new UserCreateRequest("Jane Doe", "jane@example.com", 1L, null);

        when(userRepository.existsByEmail("jane@example.com")).thenReturn(false);
        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));
        when(passwordEncoder.encode(anyString())).thenReturn("hashed-generated-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(2L);
            user.setCreatedAt(LocalDate.now());
            return user;
        });

        UserResponse response = userService.createUser(request);

        assertThat(response.generatedPassword()).isNotBlank();

        ArgumentCaptor<String> rawPasswordCaptor = ArgumentCaptor.forClass(String.class);
        verify(passwordEncoder).encode(rawPasswordCaptor.capture());
        assertThat(rawPasswordCaptor.getValue()).isEqualTo(response.generatedPassword());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getPassword()).isEqualTo("hashed-generated-password");
    }

    @Test
    void createUser_withExistingEmail_shouldThrowEmailAlreadyExistsException() {
        UserCreateRequest request = new UserCreateRequest("John Doe", "john@example.com", 1L, "MyP@ssw0rd");

        when(userRepository.existsByEmail("john@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(request))
                .isInstanceOf(EmailAlreadyExistsException.class);

        verify(roleRepository, never()).findById(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void createUser_withUnknownRole_shouldThrowRoleNotFoundException() {
        UserCreateRequest request = new UserCreateRequest("John Doe", "john@example.com", 99L, "MyP@ssw0rd");

        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(roleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.createUser(request))
                .isInstanceOf(RoleNotFoundException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void listUsers_shouldReturnPagedResponseWithoutGeneratedPassword() {
        User user = User.builder()
                .id(1L)
                .name("John Doe")
                .email("john@example.com")
                .password("hashed-password")
                .role(role)
                .createdAt(LocalDate.now())
                .build();

        Pageable pageable = PageRequest.of(0, 20);
        when(userRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(user), pageable, 1));

        PagedResponse<UserResponse> response = userService.listUsers(pageable);

        assertThat(response.totalElements()).isEqualTo(1);
        assertThat(response.totalPages()).isEqualTo(1);
        assertThat(response.page()).isEqualTo(0);
        assertThat(response.size()).isEqualTo(20);
        assertThat(response.content()).hasSize(1);
        assertThat(response.content().getFirst().id()).isEqualTo(1L);
        assertThat(response.content().getFirst().email()).isEqualTo("john@example.com");
        assertThat(response.content().getFirst().generatedPassword()).isNull();
    }
}
