package com.app.controller;

import com.app.config.CorsConfig;
import com.app.config.SecurityConfig;
import com.app.dto.request.LotRequest;
import com.app.dto.request.RejectLotRequest;
import com.app.security.CustomUserDetailsService;
import com.app.security.JwtAuthFilter;
import com.app.security.JwtService;
import com.app.service.AdminService;
import com.app.service.BookingService;
import com.app.service.DashboardService;
import com.app.service.FileStorageService;
import com.app.service.LotService;
import com.app.service.SlotService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {OwnerController.class, AdminController.class, LotController.class})
@Import({SecurityConfig.class, CorsConfig.class, JwtAuthFilter.class})
class OwnerAndAdminControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private LotService lotService;
    @MockBean private BookingService bookingService;
    @MockBean private DashboardService dashboardService;
    @MockBean private SlotService slotService;
    @MockBean private FileStorageService fileStorageService;
    @MockBean private AdminService adminService;
    @MockBean private JwtService jwtService;
    @MockBean private CustomUserDetailsService customUserDetailsService;

    @Test
    @WithMockUser(roles = "OWNER")
    void createLot_invalidFields_returns400WithFieldErrors() throws Exception {
        LotRequest invalid = new LotRequest(
                "", null, "", "",
                new BigDecimal("200.0"), new BigDecimal("13.4"),
                new BigDecimal("-5.00"), 10,
                null, null, true, false, false, null
        );

        mockMvc.perform(post("/api/v1/owner/lots")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    @Test
    @WithMockUser(roles = "DRIVER")
    void ownerAndAdminEndpoints_forbiddenForDriver() throws Exception {
        mockMvc.perform(get("/api/v1/owner/lots")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/lots")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void rejectLot_blankReason_returns400() throws Exception {
        mockMvc.perform(patch("/api/v1/admin/lots/1/reject")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RejectLotRequest(""))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("reason"));
    }

    @Test
    void publicSearch_requiresNoAuth() throws Exception {
        mockMvc.perform(get("/api/v1/lots")).andExpect(status().isOk());
    }
}
