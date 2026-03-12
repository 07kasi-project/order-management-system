package com.example.ordermanagementsystem.repository;

import com.example.ordermanagementsystem.entity.Order;
import com.example.ordermanagementsystem.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order,Long> {

    /**
     * Find order by unique order number
     * Spring Data JPA auto-generates the query from method name
     */

    Optional<Order> findByOrderNumber(String orderNumber);

    /**
     * Find all orders for a specific customer (paginated)
     * Method name convention: findBy + FieldName + OrderBy + SortField + Asc/Desc
     * for example findByCustomerIdOrderByCreatedAtAsc
     */

    Page<Order> findByCustomerIdOrderByCreatedAtDesc(String customerId, Pageable pageable);

    /**
     * Find orders by status
     */

    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    /**
     * Check if order number already exists (for duplicate validation)
     */

    boolean existsByOrderNumber(String orderNumber);

    /**
     * Count orders by customer (for analytics)
     */

    long countByCustomerId(String customerId);

    /**
     * Custom JPQL query - Find orders created within a date range
     * @Query annotation for complex queries that can't be expressed in method names
     */
    @Query("SELECT o FROM Order o WHERE o.createdAt BETWEEN :startDate AND :endDate ORDER BY o.createdAt DESC")
    Page<Order> findOrdersInDateRange(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable
    );

    /**
     * Native SQL query example (use sparingly - breaks database portability)
     * Useful when you need database-specific features
     */
    @Query(value = "SELECT * FROM ORDERS WHERE CUSTOMER_ID = :customerId AND STATUS = :status", nativeQuery = true)
    Page<Order> findByCustomerAndStatusNative(
            @Param("customerId") String customerId,
            @Param("status") String status,
            Pageable pageable
    );
}
