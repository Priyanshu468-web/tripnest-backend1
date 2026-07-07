package com.tripnest.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class UpdateTripRequest {
    // All fields optional - only non-null ones get applied (PATCH-style update via PUT)
    private String title;
    private String destination;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer travelers;
    private Double budget;
    private String status; // PLANNING, CONFIRMED, ONGOING, COMPLETED, CANCELLED
}
