package com.jian.hobbyadventure.controller;

import com.jian.hobbyadventure.service.WaypointService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WaypointController.class)
class WaypointControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WaypointService waypointService;

    @Test
    void getWaypoints_page가_1보다_작으면_400을_반환한다() throws Exception {
        mockMvc.perform(get("/api/v1/waypoints").header("X-User-Id", 1L)
                        .param("userExplorationId", "1").param("page", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getWaypoints_size가_100보다_크면_400을_반환한다() throws Exception {
        mockMvc.perform(get("/api/v1/waypoints").header("X-User-Id", 1L)
                        .param("userExplorationId", "1").param("size", "101"))
                .andExpect(status().isBadRequest());
    }
}
