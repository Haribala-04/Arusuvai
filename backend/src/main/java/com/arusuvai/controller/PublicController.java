package com.arusuvai.controller;

import com.arusuvai.dto.CommonDtos;
import com.arusuvai.dto.RestaurantDtos;
import com.arusuvai.service.AdminService;
import com.arusuvai.service.RestaurantService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints for the public landing page and the contact form. */
@RestController
@RequestMapping("/api")
public class PublicController {

    private final RestaurantService restaurantService;
    private final AdminService adminService;

    public PublicController(RestaurantService restaurantService, AdminService adminService) {
        this.restaurantService = restaurantService;
        this.adminService = adminService;
    }

    @GetMapping("/home")
    public RestaurantDtos.HomeResponse home() {
        return restaurantService.home();
    }

    @PostMapping("/contact")
    public ResponseEntity<CommonDtos.MessageResponse> contact(@Valid @RequestBody CommonDtos.ContactRequest request) {
        adminService.saveContactMessage(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CommonDtos.MessageResponse("Thank you! Your message has been received."));
    }
}
