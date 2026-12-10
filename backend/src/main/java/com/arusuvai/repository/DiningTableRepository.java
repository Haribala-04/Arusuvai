package com.arusuvai.repository;

import com.arusuvai.entity.DiningTable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DiningTableRepository extends JpaRepository<DiningTable, Long> {

    List<DiningTable> findByRestaurantIdOrderByLabelAsc(Long restaurantId);

    /** Active tables that can seat at least {@code guests} people, smallest suitable table first. */
    List<DiningTable> findByRestaurantIdAndActiveTrueAndCapacityGreaterThanEqualOrderByCapacityAscLabelAsc(
            Long restaurantId, int guests);

    long countByRestaurantId(Long restaurantId);

    boolean existsByRestaurantIdAndLabelIgnoreCase(Long restaurantId, String label);

    /**
     * Takes a row lock on the table (SELECT ... FOR UPDATE). The booking transaction calls this FIRST,
     * so two customers trying to book the same table are serialised: the second one waits and then
     * sees the first booking when it runs the overlap check.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from DiningTable t where t.id = :id")
    Optional<DiningTable> findByIdForUpdate(@Param("id") Long id);

    @Modifying
    @Query("delete from DiningTable t where t.restaurant.id = :rid")
    void deleteAllByRestaurant(@Param("rid") Long restaurantId);
}
