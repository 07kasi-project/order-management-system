package com.example.ordermanagementsystem.exception;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiErrorResponse {  // Changed name
    private LocalDateTime timestamp;
    private int status;
    private String error;
    private String message;
}