package com.arusuvai.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "restaurant_images",
        indexes = @Index(name = "idx_restaurant_images_restaurant", columnList = "restaurant_id"))
@Getter
@Setter
@NoArgsConstructor
public class RestaurantImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "restaurant_id", nullable = false)
    private Restaurant restaurant;

    /** Absolute URL, or a relative "/uploads/..." path for files uploaded to this server. */
    @Column(nullable = false, length = 500)
    private String url;

    /** "primary" is a reserved word in SQL, so the column is called is_primary. */
    @Column(name = "is_primary", nullable = false)
    private boolean primaryImage = false;
}
