package com.arusuvai.controller;

import com.arusuvai.dto.CommonDtos;
import com.arusuvai.dto.DashboardDtos;
import com.arusuvai.dto.MenuDtos;
import com.arusuvai.dto.ReservationDtos;
import com.arusuvai.dto.RestaurantDtos;
import com.arusuvai.security.AuthUser;
import com.arusuvai.service.FileStorageService;
import com.arusuvai.service.ManagementService;
import com.arusuvai.service.MenuService;
import com.arusuvai.service.OwnerService;
import com.arusuvai.service.RestaurantService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Everything under /api/owner/** requires ROLE_OWNER and only ever touches the caller's own restaurant. */
@RestController
@RequestMapping("/api/owner")
public class OwnerController {

    private final OwnerService ownerService;
    private final ManagementService managementService;
    private final RestaurantService restaurantService;
    private final MenuService menuService;
    private final FileStorageService fileStorageService;

    public OwnerController(OwnerService ownerService, ManagementService managementService,
                           RestaurantService restaurantService, MenuService menuService,
                           FileStorageService fileStorageService) {
        this.ownerService = ownerService;
        this.managementService = managementService;
        this.restaurantService = restaurantService;
        this.menuService = menuService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/dashboard")
    public DashboardDtos.Owner dashboard(@AuthenticationPrincipal AuthUser auth) {
        return ownerService.dashboard(auth);
    }

    @GetMapping("/restaurant")
    public RestaurantDtos.Detail restaurant(@AuthenticationPrincipal AuthUser auth) {
        return restaurantService.detail(restaurantService.requireOwnRestaurant(auth));
    }

    // ------------------------------------------------------------------ reservations

    @GetMapping("/reservations")
    public CommonDtos.PageResponse<ReservationDtos.ReservationDto> reservations(
            @AuthenticationPrincipal AuthUser auth,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ownerService.reservations(auth, status, page, size);
    }

    @PutMapping("/reservations/{id}/status")
    public ReservationDtos.ReservationDto updateStatus(@AuthenticationPrincipal AuthUser auth,
                                                       @PathVariable Long id,
                                                       @Valid @RequestBody ReservationDtos.StatusRequest request) {
        return ownerService.updateStatus(auth, id, request.status());
    }

    // ------------------------------------------------------------------ opening hours

    @PutMapping("/hours")
    public List<RestaurantDtos.OpeningHourDto> saveHours(@AuthenticationPrincipal AuthUser auth,
                                                         @Valid @RequestBody RestaurantDtos.HoursRequest request) {
        return managementService.saveHours(auth, request);
    }

    // ------------------------------------------------------------------ images

    /** Uploads a file and returns its URL (use it for restaurant images or menu item images). */
    @PostMapping(value = "/uploads", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CommonDtos.UrlResponse> upload(@RequestPart("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CommonDtos.UrlResponse(fileStorageService.storeImage(file)));
    }

    @PostMapping("/images")
    public ResponseEntity<RestaurantDtos.ImageDto> addImage(@AuthenticationPrincipal AuthUser auth,
                                                            @Valid @RequestBody RestaurantDtos.ImageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(managementService.addImage(auth, request));
    }

    @PutMapping("/images/{id}/primary")
    public RestaurantDtos.ImageDto makePrimary(@AuthenticationPrincipal AuthUser auth, @PathVariable Long id) {
        return managementService.makePrimary(auth, id);
    }

    @DeleteMapping("/images/{id}")
    public ResponseEntity<Void> deleteImage(@AuthenticationPrincipal AuthUser auth, @PathVariable Long id) {
        managementService.deleteImage(auth, id);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------ tables

    @GetMapping("/tables")
    public List<ReservationDtos.TableDto> tables(@AuthenticationPrincipal AuthUser auth) {
        return managementService.listTables(auth);
    }

    @PostMapping("/tables")
    public ResponseEntity<ReservationDtos.TableDto> createTable(@AuthenticationPrincipal AuthUser auth,
                                                                @Valid @RequestBody ReservationDtos.TableRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(managementService.createTable(auth, request));
    }

    @PutMapping("/tables/{id}")
    public ReservationDtos.TableDto updateTable(@AuthenticationPrincipal AuthUser auth, @PathVariable Long id,
                                                @Valid @RequestBody ReservationDtos.TableRequest request) {
        return managementService.updateTable(auth, id, request);
    }

    @DeleteMapping("/tables/{id}")
    public ResponseEntity<Void> deleteTable(@AuthenticationPrincipal AuthUser auth, @PathVariable Long id) {
        managementService.deleteTable(auth, id);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------ menu & categories

    /** The owner's full menu, including empty categories and unavailable items. */
    @GetMapping("/menu")
    public List<MenuDtos.CategoryDto> menu(@AuthenticationPrincipal AuthUser auth) {
        return menuService.ownerMenu(restaurantService.requireOwnRestaurant(auth).getId());
    }

    @PostMapping("/categories")
    public ResponseEntity<MenuDtos.CategoryDto> createCategory(@AuthenticationPrincipal AuthUser auth,
                                                               @Valid @RequestBody MenuDtos.CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(menuService.createCategory(auth, request));
    }

    @PutMapping("/categories/{id}")
    public MenuDtos.CategoryDto renameCategory(@AuthenticationPrincipal AuthUser auth, @PathVariable Long id,
                                               @Valid @RequestBody MenuDtos.CategoryRequest request) {
        return menuService.renameCategory(auth, id, request);
    }

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<Void> deleteCategory(@AuthenticationPrincipal AuthUser auth, @PathVariable Long id) {
        menuService.deleteCategory(auth, id);
        return ResponseEntity.noContent().build();
    }
}
