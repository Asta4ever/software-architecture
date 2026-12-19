package com.travelbook.hotel_service.dto;
import java.util.UUID;
public record HotelResponse(UUID id,String name,String city,String country,String address,Integer stars) {}
