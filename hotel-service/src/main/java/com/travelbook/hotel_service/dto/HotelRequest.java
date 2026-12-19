package com.travelbook.hotel_service.dto;
import jakarta.validation.constraints.*;

public record HotelRequest(@NotBlank String name,@NotBlank String city,@NotBlank String country,
                           String address,@NotNull @Min(1) @Max(5) Integer stars) {}
