package com.tripnest.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CreateTripRequest {

    @NotBlank(message = "Trip title is required")
    private String title;

    @NotBlank(message = "Destination is required")
    private String destination;

    private LocalDate startDate;
    private LocalDate endDate;

    @Min(value = 1, message = "There must be at least 1 traveler")
    private Integer travelers = 1;

    @Min(value = 0, message = "Budget cannot be negative")
    private Double budget = 0.0;
}
