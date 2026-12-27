package com.travelbook.hotel_service;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelbook.hotel_service.dto.HotelReservationRequest;
import com.travelbook.hotel_service.entity.Hotel;
import com.travelbook.hotel_service.entity.Room;
import com.travelbook.hotel_service.repository.HotelRepository;
import com.travelbook.hotel_service.repository.RoomRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
class HotelServiceApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private HotelRepository hotelRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Test
    void contextLoads() {
    }

    @Test
    void paginatedListSupportsValidSortAndRejectsSwaggerPlaceholder() throws Exception {
        mockMvc.perform(get("/api/hotels")
                        .param("page", "0")
                        .param("size", "1")
                        .param("sort", "name,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(1));

        mockMvc.perform(get("/api/hotels")
                        .param("page", "0")
                        .param("size", "1")
                        .param("sort", "[\"string\"]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("Unsupported hotel sort field")));
    }

    @Test
    @Transactional
    void hotelCrudSearchRoomsAndValidationWork() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String city = "HotelTestCity-" + suffix;
        String hotelJson = """
                {"name":"Hotel-%s","city":"%s","country":"Testland","address":"Test address","stars":4}
                """.formatted(suffix, city);

        MvcResult created = mockMvc.perform(post("/api/hotels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(hotelJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Hotel-" + suffix))
                .andReturn();
        JsonNode createdBody = objectMapper.readTree(created.getResponse().getContentAsString());
        UUID hotelId = UUID.fromString(createdBody.path("id").asText());

        mockMvc.perform(get("/api/hotels/{id}", hotelId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(hotelId.toString()));
        mockMvc.perform(get("/api/hotels/search").param("city", city))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/api/hotels/{id}/rooms", hotelId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        String updatedJson = """
                {"name":"Updated Hotel-%s","city":"%s","country":"Testland","address":"Updated address","stars":5}
                """.formatted(suffix, city);
        mockMvc.perform(put("/api/hotels/{id}", hotelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatedJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Hotel-" + suffix))
                .andExpect(jsonPath("$.stars").value(5));

        mockMvc.perform(post("/api/hotels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"city\":\"\",\"country\":\"\",\"stars\":0}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/hotels/{id}", hotelId))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/hotels/{id}", hotelId))
                .andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void hotelReservationCanBeCreatedReadAndCancelled() throws Exception {
        Hotel hotel = new Hotel();
        hotel.setName("Reservation Test Hotel " + UUID.randomUUID());
        hotel.setCity("Test City");
        hotel.setCountry("Testland");
        hotel = hotelRepository.saveAndFlush(hotel);

        Room room = new Room();
        room.setHotel(hotel);
        room.setRoomType("Standard");
        room.setPricePerNight(new BigDecimal("80.00"));
        room.setCapacity(2);
        room.setAvailableRooms(2);
        room = roomRepository.saveAndFlush(room);

        LocalDate checkIn = LocalDate.now().plusDays(10);
        HotelReservationRequest request = new HotelReservationRequest(
                UUID.randomUUID(), UUID.randomUUID(), room.getId(),
                checkIn, checkIn.plusDays(2), 1, 2);
        MvcResult reserved = mockMvc.perform(post("/api/hotels/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("RESERVED"))
                .andReturn();
        UUID reservationId = UUID.fromString(objectMapper
                .readTree(reserved.getResponse().getContentAsString()).path("id").asText());

        mockMvc.perform(get("/api/hotels/reservations/{id}", reservationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(reservationId.toString()));
        mockMvc.perform(put("/api/hotels/reservations/{id}/cancel", reservationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void openApiUsesCurrentOriginAndDocumentsPageableQueryParameters() throws Exception {
        MvcResult result = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode document = objectMapper.readTree(result.getResponse().getContentAsString());

        assertEquals("/", document.at("/servers/0/url").asText());
        JsonNode parameters = document.at("/paths/~1api~1hotels/get/parameters");
        List<String> names = parameters.findValuesAsText("name");
        assertTrue(names.containsAll(List.of("page", "size", "sort")));
        assertTrue(document.at("/paths/~1api~1hotels/get/description").asText()
                .contains("sort=name,asc"));
    }

    @Test
    void allowsGatewayCorsPreflight() throws Exception {
        mockMvc.perform(options("/api/hotels")
                        .header("Origin", "http://localhost:8080")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:8080"));
    }
}
