package com.shipay.user_api.controller;

import com.shipay.user_api.TestcontainersConfiguration;
import com.shipay.user_api.domain.entity.Role;
import com.shipay.user_api.domain.entity.User;
import com.shipay.user_api.dto.UserCreateRequest;
import com.shipay.user_api.repository.RoleRepository;
import com.shipay.user_api.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class UserCreationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Long roleId;

    @BeforeEach
    void setUp() {
        Role role = roleRepository.findAll().getFirst();
        roleId = role.getId();
    }

    @Test
    void createUser_withValidPayload_persistsUserAndReturns201() throws Exception {
        UserCreateRequest request = new UserCreateRequest("Alice Smith", "alice@example.com", roleId, "Str0ng#Pass");

        mockMvc.perform(post("/api/v1/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.generatedPassword").doesNotExist());

        User saved = userRepository.findAll().stream()
                .filter(u -> u.getEmail().equals("alice@example.com"))
                .findFirst()
                .orElseThrow();

        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(passwordEncoder.matches("Str0ng#Pass", saved.getPassword())).isTrue();
    }

    @Test
    void createUser_withoutPassword_generatesAndPersistsHashedPassword() throws Exception {
        UserCreateRequest request = new UserCreateRequest("Bob Generated", "bob@example.com", roleId, null);

        String body = mockMvc.perform(post("/api/v1/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.generatedPassword").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        String generatedPassword = objectMapper.readTree(body).get("generatedPassword").asString();

        User saved = userRepository.findAll().stream()
                .filter(u -> u.getEmail().equals("bob@example.com"))
                .findFirst()
                .orElseThrow();

        assertThat(passwordEncoder.matches(generatedPassword, saved.getPassword())).isTrue();
    }

    @Test
    void createUser_withDuplicateEmail_returns409Conflict() throws Exception {
        UserCreateRequest request = new UserCreateRequest("Carol", "carol@example.com", roleId, "Str0ng#Pass");

        mockMvc.perform(post("/api/v1/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    void createUser_withUnknownRole_returns422UnprocessableEntity() throws Exception {
        Long unknownRoleId = roleRepository.findAll().stream()
                .mapToLong(Role::getId)
                .max()
                .orElseThrow() + 1000L;

        UserCreateRequest request = new UserCreateRequest("Dave", "dave@example.com", unknownRoleId, "Str0ng#Pass");

        mockMvc.perform(post("/api/v1/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableContent());

        Optional<User> persisted = userRepository.findAll().stream()
                .filter(u -> u.getEmail().equals("dave@example.com"))
                .findFirst();
        assertThat(persisted).isEmpty();
    }
}
