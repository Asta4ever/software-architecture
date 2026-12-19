package com.travelbook.hotel_service.exception;

public class Exceptions {
    public static class ResourceNotFoundException extends RuntimeException {
        public ResourceNotFoundException(String message){super(message);}
    }
}
