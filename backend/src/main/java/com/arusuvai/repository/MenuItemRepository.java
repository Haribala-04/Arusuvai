package com.arusuvai.repository;

import com.arusuvai.entity.MenuItem;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

    @Query("select m from MenuItem m join fetch m.category c where m.restaurant.id = :rid order by c.name, m.name")
    List<MenuItem> findByRestaurantWithCategory(@Param("rid") Long restaurantId);

    @Query("""
            select m from MenuItem m join fetch m.category join fetch m.restaurant r
            where m.popular = true and m.available = true and r.active = true
            order by r.rating desc, m.name asc
            """)
    List<MenuItem> findPopularDishes(Pageable pageable);

    long countByCategoryId(Long categoryId);

    @Modifying
    @Query("delete from MenuItem m where m.restaurant.id = :rid")
    void deleteAllByRestaurant(@Param("rid") Long restaurantId);
}
