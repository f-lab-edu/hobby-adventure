package com.jian.hobbyadventure.controller;

import java.nio.charset.StandardCharsets;
import com.jian.hobbyadventure.service.WaypointService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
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

    @Test
    void 여정의_장소가_255자를_넘으면_400을_반환한다() throws Exception {
        String tooLong = "가".repeat(256);

        send(HttpMethod.POST, "/api/v1/waypoints", "{\"userExplorationId\": 1, \"placeName\": \"%s\", \"checkedAt\": \"2026-01-01T10:00:00\"}".formatted(tooLong))
                .andExpect(status().isBadRequest());
        send(HttpMethod.PATCH, "/api/v1/waypoints/1", "{\"placeName\": \"%s\"}".formatted(tooLong))
                .andExpect(status().isBadRequest());
    }

    private ResultActions send(HttpMethod method, String url, String json) throws Exception {
        MockMultipartFile requestPart = new MockMultipartFile("request", "", MediaType.APPLICATION_JSON_VALUE, json.getBytes(StandardCharsets.UTF_8));
        return mockMvc.perform(multipart(method, url).file(requestPart).header("X-User-Id", 1L));
    }
}
