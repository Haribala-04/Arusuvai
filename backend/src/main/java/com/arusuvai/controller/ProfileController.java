package com.arusuvai.controller;

import com.arusuvai.dto.AuthDtos;
import com.arusuvai.dto.CommonDtos;
import com.arusuvai.security.AuthUser;
import com.arusuvai.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Profile of the logged-in user (any role). */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public AuthDtos.UserDto get(@AuthenticationPrincipal AuthUser auth) {
        return profileService.get(auth);
    }

    @PutMapping
    public AuthDtos.UserDto update(@AuthenticationPrincipal AuthUser auth,
                                   @Valid @RequestBody AuthDtos.UpdateProfileRequest request) {
        return profileService.update(auth, request);
    }

    @PutMapping("/password")
    public CommonDtos.MessageResponse changePassword(@AuthenticationPrincipal AuthUser auth,
                                                     @Valid @RequestBody AuthDtos.ChangePasswordRequest request) {
        profileService.changePassword(auth, request);
        return new CommonDtos.MessageResponse("Password updated successfully");
    }
}
