package com.example.ordermanagementsystem.service;

import com.example.ordermanagementsystem.entity.Inventory;
import com.example.ordermanagementsystem.entity.OrderItem;
import com.example.ordermanagementsystem.exception.InsufficientStockException;
import com.example.ordermanagementsystem.exception.ProductNotFoundException;
import com.example.ordermanagementsystem.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class InventoryService {

    private final InventoryRepository inventoryRepository;

    /**
     * Reserve stock when order is placed
     * Uses pessimistic locking to prevent overselling
     *
     * @throws InsufficientStockException if not enough stock
     * @throws ProductNotFoundException if product doesn't exist
     */
    public void reserveStock(Long orderId, List<OrderItem> items) {
        log.info("Reserving stock for order: {}", orderId);

        for (OrderItem item : items) {
            // Lock the inventory row to prevent concurrent modifications
            Inventory inventory = inventoryRepository
                    .findByProductIdWithLock(item.getProductId())
                    .orElseThrow(() -> new ProductNotFoundException(
                            "Product not found: " + item.getProductId()));

            // Check if enough stock available
            if (inventory.getAvailableQuantity() < item.getQuantity()) {
                throw new InsufficientStockException(
                        "Insufficient stock for product: " + item.getProductId() +
                                ". Available: " + inventory.getAvailableQuantity() +
                                ", Required: " + item.getQuantity());
            }

            // Deduct stock
            inventory.setAvailableQuantity(
                    inventory.getAvailableQuantity() - item.getQuantity()
            );

            inventoryRepository.save(inventory);

            log.info("Reserved {} units of product {} for order {}",
                    item.getQuantity(), item.getProductId(), orderId);
        }
    }

    /**
     * Release stock when order is cancelled
     * Returns inventory back to available quantity
     */
    public void releaseStock(Long orderId, List<OrderItem> items) {
        log.info("Releasing stock for cancelled order: {}", orderId);

        for (OrderItem item : items) {
            Inventory inventory = inventoryRepository
                    .findByProductId(item.getProductId())
                    .orElseThrow(() -> new ProductNotFoundException(
                            "Product not found: " + item.getProductId()));

            // Add stock back
            inventory.setAvailableQuantity(
                    inventory.getAvailableQuantity() + item.getQuantity()
            );

            inventoryRepository.save(inventory);

            log.info("Released {} units of product {} from order {}",
                    item.getQuantity(), item.getProductId(), orderId);
        }
    }

    /**
     * Get available quantity for a product
     */
    @Transactional(readOnly = true)
    public Integer getAvailableQuantity(String productId) {
        return inventoryRepository.findByProductId(productId)
                .map(Inventory::getAvailableQuantity)
                .orElse(0);
    }
}