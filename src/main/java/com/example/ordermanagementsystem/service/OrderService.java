package com.example.ordermanagementsystem.service;


import com.example.ordermanagementsystem.dto.CreateOrderRequest;
import com.example.ordermanagementsystem.dto.OrderResponse;
import com.example.ordermanagementsystem.dto.UpdateOrderStatusRequest;
import com.example.ordermanagementsystem.entity.Order;
import com.example.ordermanagementsystem.entity.OrderItem;
import com.example.ordermanagementsystem.entity.OrderStatus;
import com.example.ordermanagementsystem.exception.OrderNotFoundException;
import com.example.ordermanagementsystem.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional // All methods run in a transaction by default
@RequiredArgsConstructor // Lombok generates constructor for final fields
@Slf4j  // Lombok generates logger
public class OrderService {
    private final OrderRepository orderRepository;
    private final InventoryService inventoryService;  // ADD THIS
    private final AuditService auditService; //Audit changes
    /**
     * Create a new order
     * @Transactional ensures atomic operation (all or nothing)
     */
    /**
     * Create order with inventory reservation
     *
     * Transaction flow:
     * 1. Create order and items
     * 2. Reserve inventory (can fail)
     * If step 2 fails → rollback (order and items deleted)
     */
    public OrderResponse createOrder (CreateOrderRequest request){
        log.info("Creating order for customer: {}", request.getCustomerId());

        // Step 1: Create order
        Order order = new Order();
        order.setCustomerId(request.getCustomerId());
        order.setTotalAmount(request.getTotalAmount());
        order.setCustomerEmail(request.getCustomerEmail());
        // status, orderNumber, timestamps set by @PrePersist

        // Step 2: Create order items
        List<OrderItem> orderItems = new ArrayList<>();
        for (var itemRequest : request.getItems()) {
            OrderItem item = new OrderItem();
            item.setProductId(itemRequest.getProductId());
            item.setQuantity(itemRequest.getQuantity());
            item.setPrice(itemRequest.getPrice());
            order.addItem(item);  // Sets bidirectional relationship
            orderItems.add(item);
        }

        // Step 3: Save order (cascades to items)
        Order savedOrder = orderRepository.save(order);
        log.info("Order saved: {}", savedOrder.getOrderNumber());

        try {
            // Step 4: Reserve inventory (joins this transaction)
            inventoryService.reserveStock(savedOrder.getId(), orderItems);
            log.info("Inventory reserved for order: {}", savedOrder.getOrderNumber());
            // Step 5: Log success (TX2 - REQUIRES_NEW)

            auditService.logOrderCreated(
                    savedOrder.getCustomerId(),
                    savedOrder.getId(),
                    savedOrder.getOrderNumber()
            );
            
            return OrderResponse.from(savedOrder);

        } catch (Exception e) {
            // Step 6: Log failure (TX2 - REQUIRES_NEW)
            // This will commit even though main TX1 rolls back!
            auditService.logOrderFailed(request.getCustomerId(), e.getMessage());

            // Inventory reservation failed
            // Transaction will rollback automatically
            // Order and items will be deleted from database
            log.error("Failed to reserve inventory for order: {}. Rolling back.",
                    savedOrder.getOrderNumber(), e);
            throw e;  // Re-throw to trigger rollback
        }
    }

    /**
     * Get order by ID
     * @Transactional(readOnly = true) - optimization for read operations
     */
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id ){
        log.debug("Fetching order by id: {}", id);
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));

        return OrderResponse.from(order);
    }
    /**
     * Get order by order number
     */
    @Transactional(readOnly = true)
    public OrderResponse getOrderByOrdernumber(String orderNumber){
        log.debug("Fetching order by orderNumber: {}", orderNumber);
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new OrderNotFoundException(orderNumber));
        return OrderResponse.from(order);
    }

    /**
     * Get all orders with pagination
     * Default: page 0, size 20, sorted by createdAt descending
     */
    @Transactional(readOnly = true)
    public Page<OrderResponse> getAllOrders(int page,int size){
        log.debug("Fetching orders - page: {}, size: {}", page, size);

        Pageable pageable = PageRequest.of(page,size, Sort.by("createdAt").descending());

        Page<Order> orders = orderRepository.findAll(pageable);

        // Convert Page<Order> to Page<OrderResponse>
        return orders.map(OrderResponse::from);
    }

    /**
     * Get orders by customer ID
     */
    @Transactional(readOnly = true)
    public Page<OrderResponse> getOrdersByCustomer(String customerId, int page, int size) {
        log.debug("Fetching orders for customer: {}", customerId);

        Pageable pageable = PageRequest.of(page, size);

        Page<Order> orders = orderRepository.findByCustomerIdOrderByCreatedAtDesc(customerId, pageable);

        return orders.map(OrderResponse::from);
    }

    /**
     * Update order status
     * Demonstrates: fetching entity, modifying, automatic save on transaction commit
     */
    public OrderResponse updateOrderStatus(Long id, UpdateOrderStatusRequest request) {
        log.info("Updating order {} to status: {}", id, request.getStatus());

        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));

        // Business validation example
        if (order.getStatus() == OrderStatus.DELIVERED) {
            throw new IllegalStateException("Cannot change status of delivered order");
        }

        order.setStatus(request.getStatus());
        // No need to call save() - JPA dirty checking auto-saves on transaction commit
        // But we'll call it explicitly for clarity
        Order updatedOrder = orderRepository.save(order);

        log.info("Order status updated successfully");

        return OrderResponse.from(updatedOrder);
    }

    /**
     * Cancel order (soft delete - just change status)
     */
    public OrderResponse cancelOrder(Long id) {
        log.info("Cancelling order: {}", id);

        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));

        if (order.getStatus() == OrderStatus.DELIVERED) {
            throw new IllegalStateException("Cannot cancel delivered order");
        }
        // Release inventory back to stock
        inventoryService.releaseStock(order.getId(), order.getItems());
        order.setStatus(OrderStatus.CANCELLED);
        Order cancelledOrder = orderRepository.save(order);
        // Log cancellation (independent transaction)
        auditService.logOrderCancelled(
                order.getCustomerId(),
                order.getId(),
                "User requested cancellation"
        );

        log.info("Order cancelled successfully");

        return OrderResponse.from(cancelledOrder);
    }

    /**
     * Delete order permanently (hard delete)
     * Only for demonstration - in real systems, never delete order data!
     */
    public void deleteOrder(Long id) {
        log.warn("Permanently deleting order: {}", id);

        if (!orderRepository.existsById(id)) {
            throw new OrderNotFoundException(id);
        }

        orderRepository.deleteById(id);

        log.info("Order deleted successfully");
    }

    /**
     * Update multiple orders in a single transaction
     *
     * Batch processing benefits:
     * - Single transaction (faster)
     * - Single database connection
     * - Rollback applies to ALL updates
     *
     * Use case: Daily batch job to ship all confirmed orders
     */
    @Transactional
    public List<OrderResponse> updateOrderStatusBatch(List<Long> orderIds, OrderStatus newStatus) {
        log.info("Batch updating {} orders to status: {}", orderIds.size(), newStatus);

        List<OrderResponse> responses = new ArrayList<>();

        for (Long orderId : orderIds) {
            try {
                Order order = orderRepository.findById(orderId)
                        .orElseThrow(() -> new OrderNotFoundException(orderId));

                // Business validation
                if (order.getStatus() == OrderStatus.CANCELLED) {
                    log.warn("Skipping cancelled order: {}", orderId);
                    continue;
                }

                order.setStatus(newStatus);
                Order updated = orderRepository.save(order);
                responses.add(OrderResponse.from(updated));

            } catch (Exception e) {
                log.error("Failed to update order {}: {}", orderId, e.getMessage());
                // Decision: Continue or fail entire batch?
                // throw e;  // Uncomment to rollback entire batch on any failure
            }
        }

        log.info("Batch update completed: {} orders updated", responses.size());
        return responses;
    }
}
