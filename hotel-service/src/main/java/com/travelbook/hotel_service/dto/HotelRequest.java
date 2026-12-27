package com.travelbook.hotel_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record HotelRequest(@NotBlank @Schema(example = "Hotel Carthage") String name,@NotBlank @Schema(example = "Tunis") String city,@NotBlank @Schema(example = "Tunisia") String country,
                           @Schema(example = "10 Avenue Habib Bourguiba") String address,@NotNull @Min(1) @Max(5) @Schema(example = "4") Integer stars) {}
