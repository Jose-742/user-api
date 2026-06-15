package com.shipay.user_api.controller;

import com.shipay.user_api.TestcontainersConfiguration;
import com.shipay.user_api.domain.entity.Role;
import com.shipay.user_api.dto.UserCreateRequest;
import com.shipay.user_api.repository.RoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class UserListingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RoleRepository roleRepository;

    private Long roleId;

    @BeforeEach
    void setUp() {
        Role role = roleRepository.findAll().getFirst();
        roleId = role.getId();
    }

    @Test
    void listUsers_returnsPersistedUsersWithoutGeneratedPassword() throws Exception {
        UserCreateRequest request = new UserCreateRequest("Erin Lister", "erin@example.com", roleId, "Str0ng#Pass");

        mockMvc.perform(post("/api/v1/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/user").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.email=='erin@example.com')]").exists())
                .andExpect(jsonPath("$.content[?(@.email=='erin@example.com')].generatedPassword").value(contains(nullValue())))
                .andExpect(jsonPath("$.totalElements").isNumber());
    }

    @Test
    void listUsers_withoutPaginationParams_usesDefaultPageSize() throws Exception {
        mockMvc.perform(get("/api/v1/user"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.page").value(0));
    }

    @Test
    void listUsers_withSortParam_returns200WithRequestedPageSize() throws Exception {
        mockMvc.perform(get("/api/v1/user").param("sort", "name,desc").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(5));
    }
}
