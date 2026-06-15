package com.shipay.user_api.controller;

import com.shipay.user_api.dto.PagedResponse;
import com.shipay.user_api.dto.RoleResponse;
import com.shipay.user_api.dto.UserCreateRequest;
import com.shipay.user_api.dto.UserResponse;
import com.shipay.user_api.exception.EmailAlreadyExistsException;
import com.shipay.user_api.exception.RoleNotFoundException;
import com.shipay.user_api.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @Test
    void createUser_withValidPayload_shouldReturn201Created() throws Exception {
        UserCreateRequest request = new UserCreateRequest("John Doe", "john@example.com", 1L, "MyP@ssw0rd");
        UserResponse response = new UserResponse(
                1L, "John Doe", "john@example.com",
                new RoleResponse(1L, "USER"), LocalDate.now(), null);

        when(userService.createUser(any(UserCreateRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/user/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("John Doe"))
                .andExpect(jsonPath("$.email").value("john@example.com"))
                .andExpect(jsonPath("$.role.id").value(1))
                .andExpect(jsonPath("$.generatedPassword").doesNotExist());
    }

    @Test
    void createUser_withoutPassword_shouldReturnGeneratedPassword() throws Exception {
        UserCreateRequest request = new UserCreateRequest("Jane Doe", "jane@example.com", 1L, null);
        UserResponse response = new UserResponse(
                2L, "Jane Doe", "jane@example.com",
                new RoleResponse(1L, "USER"), LocalDate.now(), "G3n3r@ted1");

        when(userService.createUser(any(UserCreateRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.generatedPassword").value("G3n3r@ted1"));
    }

    @Test
    void createUser_withMissingRequiredFields_shouldReturn400WithFieldErrors() throws Exception {
        String invalidPayload = """
                {
                    "name": "",
                    "email": "not-an-email"
                }
                """;

        mockMvc.perform(post("/api/v1/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").value("name is required"))
                .andExpect(jsonPath("$.fieldErrors.email").value("email must be a well-formed email address"))
                .andExpect(jsonPath("$.fieldErrors.roleId").value("roleId is required"));
    }

    @Test
    void createUser_withTooShortPassword_shouldReturn400WithSizeMessage() throws Exception {
        String invalidPayload = """
                {
                    "name": "John Doe",
                    "email": "john@example.com",
                    "roleId": 1,
                    "password": "short"
                }
                """;

        mockMvc.perform(post("/api/v1/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").value("password must be between 8 and 100 characters"));
    }

    @Test
    void createUser_withDuplicateEmail_shouldReturn409Conflict() throws Exception {
        UserCreateRequest request = new UserCreateRequest("John Doe", "john@example.com", 1L, "MyP@ssw0rd");

        when(userService.createUser(any(UserCreateRequest.class)))
                .thenThrow(new EmailAlreadyExistsException("john@example.com"));

        mockMvc.perform(post("/api/v1/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void createUser_withUnknownRole_shouldReturn422UnprocessableEntity() throws Exception {
        UserCreateRequest request = new UserCreateRequest("John Doe", "john@example.com", 99L, "MyP@ssw0rd");

        when(userService.createUser(any(UserCreateRequest.class)))
                .thenThrow(new RoleNotFoundException(99L));

        mockMvc.perform(post("/api/v1/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void listUsers_withDefaultPagination_shouldReturn200WithPagedUsers() throws Exception {
        UserResponse user = new UserResponse(
                1L, "John Doe", "john@example.com",
                new RoleResponse(1L, "USER"), LocalDate.now(), null);

        when(userService.listUsers(any()))
                .thenReturn(PagedResponse.from(new PageImpl<>(List.of(user), PageRequest.of(0, 20), 1)));

        mockMvc.perform(get("/api/v1/user"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].email").value("john@example.com"))
                .andExpect(jsonPath("$.content[0].generatedPassword").doesNotExist())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }
}
