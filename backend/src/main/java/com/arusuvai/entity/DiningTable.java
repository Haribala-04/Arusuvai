package com.arusuvai.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "dining_tables",
        uniqueConstraints = @UniqueConstraint(name = "uk_dining_tables_label", columnNames = {"restaurant_id", "label"}))
@Getter
@Setter
@NoArgsConstructor
public class DiningTable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "restaurant_id", nullable = false)
    private Restaurant restaurant;

    /** Human readable table name, e.g. "T1" or "Window 2". */
    @Column(nullable = false, length = 30)
    private String label;

    @Column(nullable = false)
    private int capacity;

    /** Inactive tables are never offered to customers. */
    @Column(nullable = false)
    private boolean active = true;
}
