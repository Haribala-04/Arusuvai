package com.arusuvai.repository;

import com.arusuvai.entity.RestaurantImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface RestaurantImageRepository extends JpaRepository<RestaurantImage, Long> {

    List<RestaurantImage> findByRestaurantIdOrderByPrimaryImageDescIdAsc(Long restaurantId);

    List<RestaurantImage> findByRestaurantIdIn(Collection<Long> restaurantIds);

    long countByRestaurantId(Long restaurantId);

    @Modifying
    @Query("delete from RestaurantImage i where i.restaurant.id = :rid")
    void deleteAllByRestaurant(@Param("rid") Long restaurantId);
}
