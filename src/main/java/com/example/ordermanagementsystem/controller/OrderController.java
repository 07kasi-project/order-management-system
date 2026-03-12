package com.example.ordermanagementsystem.controller;


import com.example.ordermanagementsystem.dto.BatchUpdateStatusRequest;
import com.example.ordermanagementsystem.dto.CreateOrderRequest;
import com.example.ordermanagementsystem.dto.OrderResponse;
import com.example.ordermanagementsystem.dto.UpdateOrderStatusRequest;
import com.example.ordermanagementsystem.entity.Order;
import com.example.ordermanagementsystem.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for Order Management
 * Base URL: http://localhost:8080/api/orders
 */
@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    /**
     * Create new order
     * POST /api/orders
     *
     * Request Body:
     * {
     *   "customerId": "CUST001",
     *   "totalAmount": 99.99,
     *   "customerEmail": "customer@example.com"
     * }
     *
     * Response: 201 Created
     */

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder (@RequestBody CreateOrderRequest request){
        log.info("REST: Creating order for customer: {}", request.getCustomerId());

        OrderResponse response = orderService.createOrder(request);
        // 201 Created with Location header would be ideal:
        // URI location = ServletUriComponentsBuilder
        //     .fromCurrentRequest()
        //     .path("/{id}")
        //     .buildAndExpand(response.getId())
        //     .toUri();
        // return ResponseEntity.created(location).body(response);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }


    /**
     * Get order by ID
     * GET /api/orders/{id}
     *
     * Response: 200 OK or 404 Not Found
     */

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrderById(@PathVariable Long id){
        log.info("REST: Fetching order by id: {}", id);

        OrderResponse response = orderService.getOrderById(id);

        return ResponseEntity.ok(response);
    }

    /**
     * Get all orders (paginated)
     * GET /api/orders?page=0&size=20
     *
     * Response: 200 OK
     * {
     *   "content": [...],
     *   "totalElements": 100,
     *   "totalPages": 5,
     *   "size": 20,
     *   "number": 0
     * }
     */

    @GetMapping
    public ResponseEntity<Page<OrderResponse>> getAllOrders( @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "20") int size){
        log.info("REST: Fetching all orders - page: {}, size: {}", page, size);
        // Validate pagination parameters
        if (page < 0) {
            throw new IllegalArgumentException("Page number must be >= 0");
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("Page size must be between 1 and 100");
        }

        Page<OrderResponse> response = orderService.getAllOrders(page, size);

        return ResponseEntity.ok(response);

    }
    /**
     * Get orders by customer ID
     * GET /api/orders/customer/{customerId}?page=0&size=20
     *
     * Response: 200 OK
     */
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<Page<OrderResponse>> getOrdersByCustomer(
            @PathVariable String customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        log.info("REST: Fetching orders for customer: {}", customerId);

        Page<OrderResponse> response = orderService.getOrdersByCustomer(customerId, page, size);

        return ResponseEntity.ok(response);
    }

    /**
     * Update order status
     * PATCH /api/orders/{id}/status
     *
     * Request Body:
     * {
     *   "status": "CONFIRMED"
     * }
     *
     * Response: 200 OK
     */
    @PatchMapping("/{id}/status")
    public ResponseEntity<OrderResponse> updateOrderStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        log.info("REST: Updating order {} status to: {}", id, request.getStatus());

        OrderResponse response = orderService.updateOrderStatus(id, request);

        return ResponseEntity.ok(response);
    }

    /**
     * Cancel order
     * POST /api/orders/{id}/cancel
     *
     * Response: 200 OK
     */
    @PostMapping("/{id}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(@PathVariable Long id) {
        log.info("REST: Cancelling order: {}", id);

        OrderResponse response = orderService.cancelOrder(id);

        return ResponseEntity.ok(response);
    }

    /**
     * Delete order (hard delete)
     * DELETE /api/orders/{id}
     *
     * Response: 204 No Content
     *
     * WARNING: Only for testing. Never delete orders in production!
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOrder(@PathVariable Long id) {
        log.warn("REST: Deleting order: {}", id);

        orderService.deleteOrder(id);

        return ResponseEntity.noContent().build();
    }

    /**
     * Batch update order status
     * POST /api/orders/batch/status
     *
     * Request body:
     * {
     *   "orderIds": [1, 2, 3],
     *   "status": "SHIPPED"
     * }
     */
    @PostMapping("/batch/status")
    public ResponseEntity<List<OrderResponse>> batchUpdateStatus(
            @RequestBody @Valid BatchUpdateStatusRequest request
    ) {
        log.info("REST: Batch updating {} orders", request.getOrderIds().size());

        List<OrderResponse> responses = orderService.updateOrderStatusBatch(
                request.getOrderIds(),
                request.getStatus()
        );

        return ResponseEntity.ok(responses);
    }
}
