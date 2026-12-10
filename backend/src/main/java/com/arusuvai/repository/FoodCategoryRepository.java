package com.arusuvai.repository;

import com.arusuvai.entity.FoodCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FoodCategoryRepository extends JpaRepository<FoodCategory, Long> {

    List<FoodCategory> findByRestaurantIdOrderByNameAsc(Long restaurantId);

    Optional<FoodCategory> findByIdAndRestaurantId(Long id, Long restaurantId);

    boolean existsByRestaurantIdAndNameIgnoreCase(Long restaurantId, String name);

    @Modifying
    @Query("delete from FoodCategory c where c.restaurant.id = :rid")
    void deleteAllByRestaurant(@Param("rid") Long restaurantId);
}
