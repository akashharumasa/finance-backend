package com.vignesh.finance.service;

import com.vignesh.finance.dto.request.LoginRequest;
import com.vignesh.finance.dto.response.JwtResponse;
import com.vignesh.finance.entity.Role;
import com.vignesh.finance.entity.User;
import com.vignesh.finance.enums.RoleType;
import com.vignesh.finance.enums.UserStatus;
import com.vignesh.finance.exception.BadRequestException;
import com.vignesh.finance.repository.RoleRepository;
import com.vignesh.finance.repository.UserRepository;
import com.vignesh.finance.security.JwtUtils;
import com.vignesh.finance.security.UserDetailsImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthService {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder encoder;

    @Autowired
    private JwtUtils jwtUtils;

    // LOGIN - All roles can login
    public JwtResponse authenticateUser(LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword())
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = jwtUtils.generateJwtToken(authentication);

        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
        List<String> roles = userDetails.getAuthorities().stream()
                .map(item -> item.getAuthority())
                .collect(Collectors.toList());

        return new JwtResponse(jwt, userDetails.getId(), userDetails.getUsername(), userDetails.getEmail(), roles);
    }

    // CREATE USER - Admin only (called by UserService)
    @Transactional
    public User createUser(String username, String email, String password, Set<RoleType> roleTypes) {
        // Check username
        if (userRepository.existsByUsername(username)) {
            throw new BadRequestException("Username is already taken!");
        }

        // Check email
        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("Email is already in use!");
        }

        // Create new user
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(encoder.encode(password));
        user.setStatus(UserStatus.ACTIVE);

        // Assign roles
        Set<Role> roles = new HashSet<>();
        for (RoleType roleType : roleTypes) {
            Role role = roleRepository.findByName(roleType)
                    .orElseThrow(() -> new RuntimeException("Error: Role " + roleType + " not found."));
            roles.add(role);
        }
        user.setRoles(roles);

        return userRepository.save(user);
    }
}