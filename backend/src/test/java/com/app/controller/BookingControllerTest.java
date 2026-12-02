package com.app.controller;

import com.app.config.CorsConfig;
import com.app.config.SecurityConfig;
import com.app.dto.request.BookingRequest;
import com.app.security.CustomUserDetailsService;
import com.app.security.JwtAuthFilter;
import com.app.security.JwtService;
import com.app.service.BookingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = BookingController.class)
@Import({SecurityConfig.class, CorsConfig.class, JwtAuthFilter.class})
class BookingControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private BookingService bookingService;
    @MockBean private JwtService jwtService;
    @MockBean private CustomUserDetailsService customUserDetailsService;

    @Test
    void qrEndpoint_withoutAuth_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/bookings/1/qr"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "OWNER")
    void bookingsEndpoint_ownerForbidden_returns403() throws Exception {
        mockMvc.perform(get("/api/v1/bookings/my"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "DRIVER")
    void createBooking_invalidPlate_returns400() throws Exception {
        BookingRequest req = new BookingRequest(
                1L,
                Instant.now().plus(2, ChronoUnit.HOURS),
                Instant.now().plus(4, ChronoUnit.HOURS),
                "INVALID@PLATE!"
        );

        mockMvc.perform(post("/api/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("vehiclePlate"));
    }
}
