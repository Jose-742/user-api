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
import com.shipay.user_api.util.PasswordGenerator;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@AllArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserResponse createUser(UserCreateRequest request) {
        validateNewUser(request);
        Role role = getRoleOrThrow(request.roleId());

        PasswordResult passwordResult = resolvePassword(request.password());

        User user = User.createWithRoleAndPassword(request, role, passwordResult.rawPassword(), passwordEncoder);
        User savedUser = userRepository.save(user);
        log.info("User created with id={}", savedUser.getId());

        return UserResponse.from(savedUser, passwordResult.isGenerated() ? passwordResult.rawPassword() : null);
    }

    @Transactional(readOnly = true)
    public PagedResponse<UserResponse> listUsers(Pageable pageable) {
        return PagedResponse.from(userRepository.findAll(pageable)
                .map(user -> UserResponse.from(user, null)));
    }

    private void validateNewUser(UserCreateRequest request) {
        if (userRepository.existsByEmail(request.email()))
            throw new EmailAlreadyExistsException(request.email());
    }

    private Role getRoleOrThrow(Long roleId) {
        return roleRepository.findById(roleId)
                .orElseThrow(() -> new RoleNotFoundException(roleId));
    }

    private PasswordResult resolvePassword(String requestedPassword) {
        boolean isGenerated = !StringUtils.hasText(requestedPassword);
        String rawPassword = isGenerated ? PasswordGenerator.generate() : requestedPassword;
        return new PasswordResult(rawPassword, isGenerated);
    }

    private record PasswordResult(String rawPassword, boolean isGenerated) {}
}
