package com.example.ordermanagementsystem.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "INVENTORY")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Inventory {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "inventory_seq")
    @SequenceGenerator(name = "inventory_seq", sequenceName = "INVENTORY_SEQ", allocationSize = 50)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String productId;

    @Column(nullable = false)
    private Integer availableQuantity;

    @Version  // Optimistic locking - prevents overselling
    private Long version;
}