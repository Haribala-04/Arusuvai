package com.arusuvai.service;

import com.arusuvai.dto.AuthDtos;
import com.arusuvai.dto.CommonDtos;
import com.arusuvai.dto.CommonDtos.PageResponse;
import com.arusuvai.dto.DashboardDtos;
import com.arusuvai.dto.ReservationDtos;
import com.arusuvai.entity.ContactMessage;
import com.arusuvai.entity.Reservation;
import com.arusuvai.entity.ReservationStatus;
import com.arusuvai.entity.RoleName;
import com.arusuvai.entity.User;
import com.arusuvai.exception.BadRequestException;
import com.arusuvai.exception.ResourceNotFoundException;
import com.arusuvai.repository.ContactMessageRepository;
import com.arusuvai.repository.ReservationRepository;
import com.arusuvai.repository.RestaurantRepository;
import com.arusuvai.repository.UserRepository;
import com.arusuvai.security.AuthUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final ReservationRepository reservationRepository;
    private final ContactMessageRepository contactMessageRepository;
    private final AuthService authService;
    private final DtoMapper mapper;
    private final Clock clock;

    public AdminService(UserRepository userRepository, RestaurantRepository restaurantRepository,
                        ReservationRepository reservationRepository, ContactMessageRepository contactMessageRepository,
                        AuthService authService, DtoMapper mapper, Clock clock) {
        this.userRepository = userRepository;
        this.restaurantRepository = restaurantRepository;
        this.reservationRepository = reservationRepository;
        this.contactMessageRepository = contactMessageRepository;
        this.authService = authService;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DashboardDtos.Admin dashboard() {
        LocalDate today = LocalDate.now(clock);

        Map<ReservationStatus, Long> byStatus = new EnumMap<>(ReservationStatus.class);
        for (ReservationStatus s : ReservationStatus.values()) {
            byStatus.put(s, 0L);
        }
        for (Object[] row : reservationRepository.countByStatusOverall()) {
            byStatus.put((ReservationStatus) row[0], (Long) row[1]);
        }
        long totalReservations = byStatus.values().stream().mapToLong(Long::longValue).sum();

        // registrations per day for the last 7 days
        Map<LocalDate, Long> registrations = new HashMap<>();
        for (User u : userRepository.findByCreatedAtGreaterThanEqual(today.minusDays(6).atStartOfDay())) {
            registrations.merge(u.getCreatedAt().toLocalDate(), 1L, Long::sum);
        }
        List<DashboardDtos.DayCount> registrationDays = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            registrationDays.add(new DashboardDtos.DayCount(day.toString(), registrations.getOrDefault(day, 0L)));
        }

        return new DashboardDtos.Admin(
                userRepository.countByRole_Name(RoleName.ROLE_CUSTOMER),
                userRepository.countByRole_Name(RoleName.ROLE_OWNER),
                restaurantRepository.count(),
                restaurantRepository.countByActiveTrue(),
                totalReservations,
                byStatus.get(ReservationStatus.PENDING),
                byStatus.entrySet().stream()
                        .map(e -> new DashboardDtos.StatusCount(e.getKey().name(), e.getValue())).toList(),
                OwnerService.lastSevenDays(reservationRepository.countPerDayOverall(today.minusDays(6), today), today),
                registrationDays,
                userRepository.findTop8ByOrderByCreatedAtDesc().stream().map(mapper::toUser).toList(),
                reservationRepository.findTop8ByOrderByCreatedAtDesc().stream().map(mapper::toReservation).toList());
    }

    // ------------------------------------------------------------------ users

    @Transactional(readOnly = true)
    public PageResponse<AuthDtos.UserDto> users(String role, String q, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(100, size)),
                Sort.by("createdAt").descending());
        String pattern = q == null || q.isBlank() ? "%" : "%" + q.trim().toLowerCase() + "%";
        Page<User> result;
        if (role == null || role.isBlank() || role.equalsIgnoreCase("ALL")) {
            result = userRepository.searchAll(pattern, pageable);
        } else {
            result = userRepository.searchByRole(AuthService.parseRole(role), pattern, pageable);
        }
        return PageResponse.from(result, mapper::toUser);
    }

    @Transactional
    public AuthDtos.UserDto createUser(AuthDtos.AdminCreateUserRequest req) {
        RoleName role = AuthService.parseRole(req.role());
        User user = authService.createUser(req.fullName(), req.email(), req.password(), req.phone(), role);
        return mapper.toUser(user);
    }

    @Transactional
    public AuthDtos.UserDto setUserActive(AuthUser admin, Long userId, boolean active) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getId().equals(admin.id()) && !active) {
            throw new BadRequestException("You cannot deactivate your own account");
        }
        user.setActive(active);
        return mapper.toUser(userRepository.save(user));
    }

    /** Owners without a restaurant, for the "add restaurant" form. */
    @Transactional(readOnly = true)
    public List<AuthDtos.UserDto> ownersWithoutRestaurant() {
        return userRepository.findOwnersWithoutRestaurant().stream().map(mapper::toUser).toList();
    }

    // ------------------------------------------------------------------ reservations / messages

    @Transactional(readOnly = true)
    public PageResponse<ReservationDtos.ReservationDto> reservations(String status, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(100, size)),
                Sort.by("reservationDate").descending().and(Sort.by("startTime").descending()));
        Page<Reservation> result;
        if (status == null || status.isBlank() || status.equalsIgnoreCase("ALL")) {
            result = reservationRepository.findAll(pageable);
        } else {
            result = reservationRepository.findByStatus(OwnerService.parseStatus(status), pageable);
        }
        return PageResponse.from(result, mapper::toReservation);
    }

    @Transactional(readOnly = true)
    public PageResponse<CommonDtos.ContactMessageDto> messages(int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(100, size)),
                Sort.by("createdAt").descending());
        return PageResponse.from(contactMessageRepository.findAll(pageable), this::toMessageDto);
    }

    @Transactional
    public void saveContactMessage(CommonDtos.ContactRequest req) {
        ContactMessage message = new ContactMessage();
        message.setName(req.name().trim());
        message.setEmail(req.email().trim());
        message.setMessage(req.message().trim());
        contactMessageRepository.save(message);
    }

    private CommonDtos.ContactMessageDto toMessageDto(ContactMessage m) {
        return new CommonDtos.ContactMessageDto(m.getId(), m.getName(), m.getEmail(), m.getMessage(), m.getCreatedAt());
    }
}
