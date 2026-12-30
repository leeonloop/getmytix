package com.getmytix.booking;

import com.getmytix.common.JwtUtil;
import com.getmytix.common.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** HTTP-level lock flow with a real JWT (minted by the shared JwtUtil). */
@SpringBootTest
@AutoConfigureMockMvc
class BookingControllerTest {

    @Autowired MockMvc mvc;
    @Autowired JwtUtil jwt;

    @Test
    void lockSeatOverHttp() throws Exception {
        String token = jwt.generateToken(7L, "u@test.in", Role.USER);
        mvc.perform(post("/api/bookings/lock")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"showId":777001,"eventTitle":"Monsoon Heist",
                                 "seatItems":[{"label":"D7","price":320},{"label":"D8","price":320}]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalAmount").value(640))
                .andExpect(jsonPath("$.bookingCode").isNotEmpty());
    }

    @Test
    void lockWithoutTokenIs401() throws Exception {
        mvc.perform(post("/api/bookings/lock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"showId\":1,\"seatItems\":[{\"label\":\"A1\",\"price\":100}]}"))
                .andExpect(status().isUnauthorized());
    }
}
