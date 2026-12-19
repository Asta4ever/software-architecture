package com.travelbook.hotel_service.dto;
import java.math.BigDecimal;
import java.util.UUID;
public record RoomResponse(UUID id,String roomType,String roomNumber,Integer capacity,Integer availableRooms,BigDecimal pricePerNight) {}
