package com.smartstock.smartstock.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "products")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    // SKU = Stock Keeping Unit = unique product code
    // Example: ELEC001, FOOD002
    @Column(nullable = false, unique = true, length = 50)
    private String sku;

    @Column(nullable = false, length = 100)
    private String category;

    // Unit of measurement: piece, kg, litre, bag, box
    @Column(nullable = false, length = 50)
    private String unit;

    @Column(name = "variant_name", length = 100)
    private String variantName;

    @Column(name = "variant_value", length = 100)
    private String variantValue;

    // Price with 2 decimal places — BigDecimal for money, never use double
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Builder.Default
    @Column(name = "storage_capacity_factor", nullable = false,
            precision = 12, scale = 4,
            columnDefinition = "numeric(12,4) not null default 1")
    private BigDecimal storageCapacityFactor = BigDecimal.ONE;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}