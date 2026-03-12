package com.example.ordermanagementsystem.dto;

import com.example.ordermanagementsystem.entity.OrderStatus;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BatchUpdateStatusRequest {

    @NotEmpty(message = "Order IDs cannot be empty")
    private List<Long> orderIds;

    @NotNull(message = "Status is required")
    private OrderStatus status;
}