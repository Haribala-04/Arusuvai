package com.arusuvai.repository;

import com.arusuvai.entity.Restaurant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {

    Optional<Restaurant> findByOwnerId(Long ownerId);

    boolean existsByOwnerId(Long ownerId);

    long countByActiveTrue();

    Optional<Restaurant> findByIdAndActiveTrue(Long id);

    List<Restaurant> findTop6ByActiveTrueOrderByRatingDescNameAsc();

    /**
     * Public search. All text parameters are lower-cased "%term%" patterns ("%" means "any"),
     * so no NULL handling is needed in the query.
     */
    @Query("""
            select r from Restaurant r
            where r.active = true
              and (lower(r.name) like :q or lower(r.cuisine) like :q)
              and (lower(r.city) like :location or lower(r.address) like :location)
              and lower(r.cuisine) like :cuisine
              and r.priceLevel between :minPrice and :maxPrice
            """)
    Page<Restaurant> search(@Param("q") String q,
                            @Param("location") String location,
                            @Param("cuisine") String cuisine,
                            @Param("minPrice") int minPrice,
                            @Param("maxPrice") int maxPrice,
                            Pageable pageable);

    @Query("select r from Restaurant r where lower(r.name) like :q or lower(r.city) like :q or lower(r.cuisine) like :q")
    Page<Restaurant> adminSearch(@Param("q") String q, Pageable pageable);

    @Query("select distinct r.city from Restaurant r where r.active = true order by r.city")
    List<String> findActiveCities();

    @Query("select r.cuisine from Restaurant r where r.active = true")
    List<String> findActiveCuisines();
}
