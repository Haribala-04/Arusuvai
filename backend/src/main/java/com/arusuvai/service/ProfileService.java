package com.arusuvai.service;

import com.arusuvai.dto.AuthDtos;
import com.arusuvai.entity.User;
import com.arusuvai.exception.BadRequestException;
import com.arusuvai.exception.ResourceNotFoundException;
import com.arusuvai.repository.UserRepository;
import com.arusuvai.security.AuthUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final DtoMapper mapper;

    public ProfileService(UserRepository userRepository, PasswordEncoder passwordEncoder, DtoMapper mapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserDto get(AuthUser auth) {
        return mapper.toUser(load(auth));
    }

    @Transactional
    public AuthDtos.UserDto update(AuthUser auth, AuthDtos.UpdateProfileRequest req) {
        User user = load(auth);
        user.setFullName(req.fullName().trim());
        user.setPhone(req.phone() == null || req.phone().isBlank() ? null : req.phone().trim());
        return mapper.toUser(userRepository.save(user));
    }

    @Transactional
    public void changePassword(AuthUser auth, AuthDtos.ChangePasswordRequest req) {
        User user = load(auth);
        if (!passwordEncoder.matches(req.currentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(req.newPassword(), user.getPassword())) {
            throw new BadRequestException("New password must be different from the current password");
        }
        user.setPassword(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
    }

    private User load(AuthUser auth) {
        return userRepository.findById(auth.id()).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
