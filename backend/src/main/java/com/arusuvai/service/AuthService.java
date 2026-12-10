package com.arusuvai.service;

import com.arusuvai.dto.AuthDtos;
import com.arusuvai.entity.Role;
import com.arusuvai.entity.RoleName;
import com.arusuvai.entity.User;
import com.arusuvai.exception.BadRequestException;
import com.arusuvai.exception.ConflictException;
import com.arusuvai.exception.ForbiddenException;
import com.arusuvai.exception.UnauthorizedException;
import com.arusuvai.repository.RoleRepository;
import com.arusuvai.repository.UserRepository;
import com.arusuvai.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String INVALID_LOGIN = "Invalid email or password";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final DtoMapper mapper;

    public AuthService(UserRepository userRepository, RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService, DtoMapper mapper) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.mapper = mapper;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest req) {
        RoleName roleName = RoleName.ROLE_CUSTOMER;
        if (req.role() != null && !req.role().isBlank()) {
            roleName = parseRole(req.role());
            if (roleName == RoleName.ROLE_ADMIN) {
                throw new ForbiddenException("Admin accounts cannot be self-registered");
            }
        }
        User user = createUser(req.fullName(), req.email(), req.password(), req.phone(), roleName);
        return new AuthDtos.AuthResponse(jwtService.generateToken(user), mapper.toUser(user));
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest req) {
        User user = userRepository.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new UnauthorizedException(INVALID_LOGIN));
        if (!passwordEncoder.matches(req.password(), user.getPassword())) {
            throw new UnauthorizedException(INVALID_LOGIN);
        }
        if (!user.isActive()) {
            throw new ForbiddenException("This account has been deactivated. Please contact support.");
        }
        return new AuthDtos.AuthResponse(jwtService.generateToken(user), mapper.toUser(user));
    }

    /** Shared by self-registration and admin user creation. Passwords are stored as BCrypt hashes only. */
    @Transactional
    public User createUser(String fullName, String email, String password, String phone, RoleName roleName) {
        String normalisedEmail = email.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalisedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException("Role " + roleName + " is missing from the database"));
        User user = new User();
        user.setFullName(fullName.trim());
        user.setEmail(normalisedEmail);
        user.setPassword(passwordEncoder.encode(password));
        user.setPhone(phone == null || phone.isBlank() ? null : phone.trim());
        user.setRole(role);
        user.setActive(true);
        return userRepository.save(user);
    }

    public static RoleName parseRole(String value) {
        try {
            return RoleName.fromShortName(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Role must be CUSTOMER, OWNER or ADMIN");
        }
    }
}
