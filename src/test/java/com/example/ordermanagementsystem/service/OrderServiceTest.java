package com.example.ordermanagementsystem.service;

import com.example.ordermanagementsystem.dto.CreateOrderRequest;
import com.example.ordermanagementsystem.dto.OrderItemRequest;
import com.example.ordermanagementsystem.dto.OrderResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class OrderServiceTest {

    @Autowired
    private OrderService orderService;

    @Test
    void testCreateOrder() {
        // Arrange - Create request with items
        OrderItemRequest item1 = new OrderItemRequest(
                "PROD-001",
                2,
                new BigDecimal("50.00")
        );

        OrderItemRequest item2 = new OrderItemRequest(
                "PROD-002",
                1,
                new BigDecimal("75.00")
        );

        CreateOrderRequest request = new CreateOrderRequest();
        request.setCustomerId("CUST-TEST");
        request.setTotalAmount(new BigDecimal("175.00"));
        request.setCustomerEmail("test@example.com");
        request.setItems(List.of(item1, item2));  // ← This was missing

        // Act
        OrderResponse response = orderService.createOrder(request);

        // Assert
        assertNotNull(response.getId());
        assertNotNull(response.getOrderNumber());
        assertEquals("CUST-TEST", response.getCustomerId());
        assertEquals(new BigDecimal("175.00"), response.getTotalAmount());
        assertEquals(2, response.getItems().size());  // Check items created

        System.out.println("Order created: " + response.getOrderNumber());
        System.out.println("Items: " + response.getItems().size());
    }
}