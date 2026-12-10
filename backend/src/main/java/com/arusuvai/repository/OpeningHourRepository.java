package com.arusuvai.repository;

import com.arusuvai.entity.RestaurantOpeningHour;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.DayOfWeek;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OpeningHourRepository extends JpaRepository<RestaurantOpeningHour, Long> {

    List<RestaurantOpeningHour> findByRestaurantId(Long restaurantId);

    List<RestaurantOpeningHour> findByRestaurantIdIn(Collection<Long> restaurantIds);

    Optional<RestaurantOpeningHour> findByRestaurantIdAndDayOfWeek(Long restaurantId, DayOfWeek dayOfWeek);

    @Modifying
    @Query("delete from RestaurantOpeningHour h where h.restaurant.id = :rid")
    void deleteAllByRestaurant(@Param("rid") Long restaurantId);
}
