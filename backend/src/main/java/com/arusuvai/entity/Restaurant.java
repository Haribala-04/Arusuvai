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
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "restaurants",
        uniqueConstraints = @UniqueConstraint(name = "uk_restaurants_owner", columnNames = "owner_id"),
        indexes = {
                @Index(name = "idx_restaurants_city", columnList = "city"),
                @Index(name = "idx_restaurants_cuisine", columnList = "cuisine"),
                @Index(name = "idx_restaurants_active", columnList = "active")
        })
@Getter
@Setter
@NoArgsConstructor
public class Restaurant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false, length = 255)
    private String address;

    /** The locality / city used for manual location search, e.g. "Adyar, Chennai". */
    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 100)
    private String cuisine;

    /** 1 = budget, 2 = moderate, 3 = upscale, 4 = fine dining. */
    @Column(nullable = false)
    private int priceLevel = 2;

    @Column(nullable = false)
    private double rating = 0.0;

    @Column(length = 20)
    private String phone;

    @Column(length = 150)
    private String email;

    /** Comma separated list, e.g. "Parking,Air Conditioning,Wi-Fi". */
    @Column(length = 500)
    private String facilities;

    @Column(nullable = false)
    private boolean active = true;

    /** How long a table is held for one reservation. */
    @Column(nullable = false)
    private int reservationDurationMinutes = 90;

    /** Gap between the start of consecutive bookable time slots. */
    @Column(nullable = false)
    private int slotIntervalMinutes = 60;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
