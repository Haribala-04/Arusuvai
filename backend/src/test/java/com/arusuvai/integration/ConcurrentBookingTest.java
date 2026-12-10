package com.arusuvai.integration;

import com.arusuvai.dto.AuthDtos;
import com.arusuvai.dto.ReservationDtos;
import com.arusuvai.entity.DiningTable;
import com.arusuvai.entity.ReservationStatus;
import com.arusuvai.entity.Restaurant;
import com.arusuvai.entity.RoleName;
import com.arusuvai.entity.User;
import com.arusuvai.repository.DiningTableRepository;
import com.arusuvai.repository.ReservationRepository;
import com.arusuvai.repository.RestaurantRepository;
import com.arusuvai.security.AuthUser;
import com.arusuvai.service.AuthService;
import com.arusuvai.service.ReservationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Many customers try to book the very same table and slot at the same instant.
 * The safety property: exactly ONE booking is stored, no matter how the threads interleave.
 */
@SpringBootTest
@ActiveProfiles("test")
class ConcurrentBookingTest {

    @Autowired ReservationService reservationService;
    @Autowired AuthService authService;
    @Autowired RestaurantRepository restaurantRepository;
    @Autowired DiningTableRepository tableRepository;
    @Autowired ReservationRepository reservationRepository;

    @Test
    void simultaneousBookingsOfOneTableProduceExactlyOneReservation() throws Exception {
        final int contenders = 8;
        Restaurant restaurant = restaurantRepository.findAll().stream()
                .filter(r -> r.getName().equals("Madras Meals House")).findFirst().orElseThrow();
        DiningTable table = tableRepository.findByRestaurantIdOrderByLabelAsc(restaurant.getId()).stream()
                .filter(t -> t.getLabel().equals("T7")).findFirst().orElseThrow();   // seats 6
        LocalDate date = LocalDate.now().plusDays(25);

        List<AuthUser> customers = new ArrayList<>();
        for (int i = 0; i < contenders; i++) {
            User u = authService.createUser("Racer " + i, "racer_" + UUID.randomUUID() + "@test.com",
                    "Secret123", null, RoleName.ROLE_CUSTOMER);
            customers.add(new AuthUser(u.getId(), u.getEmail(), RoleName.ROLE_CUSTOMER));
        }

        ExecutorService pool = Executors.newFixedThreadPool(contenders);
        CountDownLatch ready = new CountDownLatch(contenders);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();
        for (AuthUser customer : customers) {
            Callable<Void> task = () -> {
                ready.countDown();
                go.await();
                try {
                    reservationService.create(customer, new ReservationDtos.CreateRequest(
                            restaurant.getId(), table.getId(), date, java.time.LocalTime.of(19, 0), 4, null));
                    succeeded.incrementAndGet();
                } catch (Exception expectedConflict) {
                    // ConflictException (or a lock timeout) - the booking was refused, which is fine
                }
                return null;
            };
            futures.add(pool.submit(task));
        }
        ready.await(10, TimeUnit.SECONDS);
        go.countDown();
        for (Future<?> f : futures) {
            f.get(60, TimeUnit.SECONDS);
        }
        pool.shutdown();

        long stored = reservationRepository.findLive(restaurant.getId(), date, ReservationStatus.BLOCKING).stream()
                .filter(r -> r.getDiningTable().getId().equals(table.getId())).count();
        assertEquals(1, stored, "exactly one live reservation must exist for the table and slot");
        assertEquals(1, succeeded.get(), "exactly one request must succeed");
    }
}
