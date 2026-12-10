package com.arusuvai.controller;

import com.arusuvai.dto.MenuDtos;
import com.arusuvai.security.AuthUser;
import com.arusuvai.service.MenuService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Menu item management (owner for their own restaurant, admin for any). */
@RestController
@RequestMapping("/api/menu")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @PostMapping
    public ResponseEntity<MenuDtos.ItemDto> create(@AuthenticationPrincipal AuthUser auth,
                                                   @Valid @RequestBody MenuDtos.ItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(menuService.create(auth, request));
    }

    @PutMapping("/{id}")
    public MenuDtos.ItemDto update(@AuthenticationPrincipal AuthUser auth, @PathVariable Long id,
                                   @Valid @RequestBody MenuDtos.ItemRequest request) {
        return menuService.update(auth, id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal AuthUser auth, @PathVariable Long id) {
        menuService.delete(auth, id);
        return ResponseEntity.noContent().build();
    }
}
