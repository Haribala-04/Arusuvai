package com.arusuvai.controller;

import com.arusuvai.dto.ReservationDtos;
import com.arusuvai.security.AuthUser;
import com.arusuvai.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping
    public ResponseEntity<ReservationDtos.ReservationDto> create(@AuthenticationPrincipal AuthUser auth,
                                                                 @Valid @RequestBody ReservationDtos.CreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reservationService.create(auth, request));
    }

    @GetMapping("/my")
    public List<ReservationDtos.ReservationDto> mine(@AuthenticationPrincipal AuthUser auth) {
        return reservationService.myReservations(auth);
    }

    @GetMapping("/{id}")
    public ReservationDtos.ReservationDto get(@AuthenticationPrincipal AuthUser auth, @PathVariable Long id) {
        return reservationService.getById(auth, id);
    }

    @PutMapping("/{id}/cancel")
    public ReservationDtos.ReservationDto cancel(@AuthenticationPrincipal AuthUser auth, @PathVariable Long id) {
        return reservationService.cancel(auth, id);
    }
}
