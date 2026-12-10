package com.arusuvai.repository;

import com.arusuvai.entity.Reservation;
import com.arusuvai.entity.ReservationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    String GRAPH_CUSTOMER = "customer";
    String GRAPH_RESTAURANT = "restaurant";
    String GRAPH_TABLE = "diningTable";

    // ------------------------------------------------------------------ booking / availability

    /**
     * Live reservations of a table that overlap [start, end) on a date - read with a row lock so the
     * result is the latest committed data, not an older transaction snapshot.
     * Two periods overlap when existing.start &lt; new.end AND existing.end &gt; new.start.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select r from Reservation r
            where r.diningTable.id = :tableId and r.reservationDate = :date
              and r.status in :statuses and r.startTime < :end and r.endTime > :start
            """)
    List<Reservation> findOverlappingForUpdate(@Param("tableId") Long tableId,
                                               @Param("date") LocalDate date,
                                               @Param("start") LocalTime start,
                                               @Param("end") LocalTime end,
                                               @Param("statuses") Collection<ReservationStatus> statuses);

    /** Same overlap rule, but for one customer across all restaurants (nobody can sit at two tables at once). */
    @Query("""
            select count(r) from Reservation r
            where r.customer.id = :customerId and r.reservationDate = :date
              and r.status in :statuses and r.startTime < :end and r.endTime > :start
            """)
    long countCustomerOverlapping(@Param("customerId") Long customerId,
                                  @Param("date") LocalDate date,
                                  @Param("start") LocalTime start,
                                  @Param("end") LocalTime end,
                                  @Param("statuses") Collection<ReservationStatus> statuses);

    @Query("""
            select r from Reservation r
            where r.restaurant.id = :restaurantId and r.reservationDate = :date and r.status in :statuses
            """)
    List<Reservation> findLive(@Param("restaurantId") Long restaurantId,
                               @Param("date") LocalDate date,
                               @Param("statuses") Collection<ReservationStatus> statuses);

    // ------------------------------------------------------------------ lists

    @EntityGraph(attributePaths = {GRAPH_RESTAURANT, GRAPH_TABLE, GRAPH_CUSTOMER})
    @Query("""
            select r from Reservation r
            where r.customer.id = :customerId
            order by r.reservationDate desc, r.startTime desc
            """)
    List<Reservation> findByCustomer(@Param("customerId") Long customerId);

    @EntityGraph(attributePaths = {GRAPH_RESTAURANT, GRAPH_TABLE, GRAPH_CUSTOMER})
    Page<Reservation> findByRestaurantId(Long restaurantId, Pageable pageable);

    @EntityGraph(attributePaths = {GRAPH_RESTAURANT, GRAPH_TABLE, GRAPH_CUSTOMER})
    Page<Reservation> findByRestaurantIdAndStatus(Long restaurantId, ReservationStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {GRAPH_RESTAURANT, GRAPH_TABLE, GRAPH_CUSTOMER})
    @Override
    Page<Reservation> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {GRAPH_RESTAURANT, GRAPH_TABLE, GRAPH_CUSTOMER})
    Page<Reservation> findByStatus(ReservationStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {GRAPH_RESTAURANT, GRAPH_TABLE, GRAPH_CUSTOMER})
    List<Reservation> findTop8ByOrderByCreatedAtDesc();

    // ------------------------------------------------------------------ statistics

    long countByRestaurantId(Long restaurantId);

    long countByRestaurantIdAndStatus(Long restaurantId, ReservationStatus status);

    long countByRestaurantIdAndReservationDate(Long restaurantId, LocalDate date);

    long countByStatus(ReservationStatus status);

    @Query("""
            select count(r) from Reservation r
            where r.restaurant.id = :restaurantId and r.status in :statuses
              and (r.reservationDate > :date or (r.reservationDate = :date and r.startTime >= :time))
            """)
    long countUpcoming(@Param("restaurantId") Long restaurantId,
                       @Param("statuses") Collection<ReservationStatus> statuses,
                       @Param("date") LocalDate date,
                       @Param("time") LocalTime time);

    @Query("select r.status, count(r) from Reservation r where r.restaurant.id = :restaurantId group by r.status")
    List<Object[]> countByStatusForRestaurant(@Param("restaurantId") Long restaurantId);

    @Query("select r.status, count(r) from Reservation r group by r.status")
    List<Object[]> countByStatusOverall();

    @Query("""
            select r.reservationDate, count(r) from Reservation r
            where r.restaurant.id = :restaurantId and r.reservationDate between :from and :to
            group by r.reservationDate
            """)
    List<Object[]> countPerDayForRestaurant(@Param("restaurantId") Long restaurantId,
                                            @Param("from") LocalDate from,
                                            @Param("to") LocalDate to);

    @Query("""
            select r.reservationDate, count(r) from Reservation r
            where r.reservationDate between :from and :to
            group by r.reservationDate
            """)
    List<Object[]> countPerDayOverall(@Param("from") LocalDate from, @Param("to") LocalDate to);

    // ------------------------------------------------------------------ housekeeping

    /** CONFIRMED reservations whose end time has passed become COMPLETED. */
    @Modifying
    @Query("""
            update Reservation r set r.status = com.arusuvai.entity.ReservationStatus.COMPLETED, r.updatedAt = :now
            where r.status = com.arusuvai.entity.ReservationStatus.CONFIRMED
              and (r.reservationDate < :date or (r.reservationDate = :date and r.endTime < :time))
            """)
    int completeFinished(@Param("date") LocalDate date, @Param("time") LocalTime time, @Param("now") LocalDateTime now);

    /** PENDING requests the restaurant never answered before the start time are rejected (table released). */
    @Modifying
    @Query("""
            update Reservation r set r.status = com.arusuvai.entity.ReservationStatus.REJECTED, r.updatedAt = :now
            where r.status = com.arusuvai.entity.ReservationStatus.PENDING
              and (r.reservationDate < :date or (r.reservationDate = :date and r.startTime < :time))
            """)
    int expireUnanswered(@Param("date") LocalDate date, @Param("time") LocalTime time, @Param("now") LocalDateTime now);

    @Modifying
    @Query("delete from Reservation r where r.restaurant.id = :rid")
    void deleteAllByRestaurant(@Param("rid") Long restaurantId);
}
