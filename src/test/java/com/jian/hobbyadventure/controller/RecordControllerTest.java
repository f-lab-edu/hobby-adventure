package com.jian.hobbyadventure.controller;

import java.nio.charset.StandardCharsets;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.jian.hobbyadventure.common.exception.BusinessException;
import com.jian.hobbyadventure.common.exception.ErrorCode;
import com.jian.hobbyadventure.common.response.PageMeta;
import com.jian.hobbyadventure.common.response.PageResponse;
import com.jian.hobbyadventure.domain.Emotion;
import com.jian.hobbyadventure.dto.request.CreateRecordRequest;
import com.jian.hobbyadventure.dto.request.UpdateRecordRequest;
import com.jian.hobbyadventure.dto.response.CreateRecordResponse;
import com.jian.hobbyadventure.dto.response.DeleteRecordResponse;
import com.jian.hobbyadventure.dto.response.RecordArchiveCountResponse;
import com.jian.hobbyadventure.dto.response.RecordDetailResponse;
import com.jian.hobbyadventure.dto.response.RecordListItemResponse;
import com.jian.hobbyadventure.dto.response.UpdateRecordResponse;
import com.jian.hobbyadventure.service.RecordService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RecordController.class)
class RecordControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecordService recordService;

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @Test
    void getRecords_성공_시_200을_반환한다() throws Exception {
        List<RecordListItemResponse> data = List.of(
                new RecordListItemResponse(1L, 1L, 10L, "수채화 그리기 입문", 5L, "학습", "test title",
                        null, LocalDate.of(2025, 6, 1), 4, "HAPPY", "행복", LocalDateTime.now())
        );
        when(recordService.getRecords(anyLong(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(PageResponse.of(data, PageMeta.of(1, 10, 1)));

        mockMvc.perform(get("/api/v1/records").header("X-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("test title"))
                .andExpect(jsonPath("$.meta.totalElements").value(1));
    }

    @Test
    void createRecord_성공_시_201을_반환한다() throws Exception {
        CreateRecordRequest request = new CreateRecordRequest(1L, "title", LocalDate.of(2025, 6, 1), 4, Emotion.HAPPY, null, "content");
        MockMultipartFile requestPart = new MockMultipartFile("request", "", MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request));
        when(recordService.createRecord(anyLong(), any(), any())).thenReturn(new CreateRecordResponse(1L));

        mockMvc.perform(multipart("/api/v1/records").file(requestPart).header("X-User-Id", 1L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.recordId").value(1L));
    }

    @Test
    void createRecord_필수값_누락_시_400을_반환한다() throws Exception {
        CreateRecordRequest request = new CreateRecordRequest(1L, "", LocalDate.of(2025, 6, 1), 4, Emotion.HAPPY, null, "content");
        MockMultipartFile requestPart = new MockMultipartFile("request", "", MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request));

        mockMvc.perform(multipart("/api/v1/records").file(requestPart).header("X-User-Id", 1L))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getArchiveCounts_성공_시_200을_반환한다() throws Exception {
        when(recordService.getArchiveCounts(1L, null))
                .thenReturn(List.of(RecordArchiveCountResponse.of("2026-09", 3)));

        mockMvc.perform(get("/api/v1/records/archive-counts").header("X-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].month").value("2026-09"))
                .andExpect(jsonPath("$.data[0].count").value(3));
    }

    @Test
    void getArchiveCounts_categoryId_전달_시_그대로_서비스에_넘어간다() throws Exception {
        when(recordService.getArchiveCounts(1L, 5L))
                .thenReturn(List.of(RecordArchiveCountResponse.of("2026-09", 1)));

        mockMvc.perform(get("/api/v1/records/archive-counts").param("categoryId", "5").header("X-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].count").value(1));
    }

    @Test
    void getRecord_성공_시_200을_반환한다() throws Exception {
        RecordDetailResponse response = new RecordDetailResponse(
                1L, 1L, 10L, "수채화 그리기 입문", 5L, "학습", "test title",
                LocalDate.of(2025, 6, 1), 4, "HAPPY", "행복", null, "content",
                List.of(), LocalDateTime.now(), LocalDateTime.now()
        );
        when(recordService.getRecord(1L, 1L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/records/1").header("X-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recordId").value(1L))
                .andExpect(jsonPath("$.data.title").value("test title"));
    }

    @Test
    void getRecord_존재하지_않으면_404를_반환한다() throws Exception {
        doThrow(new BusinessException(ErrorCode.NOT_FOUND)).when(recordService).getRecord(anyLong(), anyLong());

        mockMvc.perform(get("/api/v1/records/1").header("X-User-Id", 1L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("요청하신 정보를 찾을 수 없습니다."));
    }

    @Test
    void getRecord_다른_유저_접근_시_403을_반환한다() throws Exception {
        doThrow(new BusinessException(ErrorCode.FORBIDDEN)).when(recordService).getRecord(anyLong(), anyLong());

        mockMvc.perform(get("/api/v1/records/1").header("X-User-Id", 2L))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("접근 권한이 없습니다."));
    }

    @Test
    void updateRecord_성공_시_200을_반환한다() throws Exception {
        MockMultipartFile requestPart = new MockMultipartFile("request", "", MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(new UpdateRecordRequest("new title", null, null, null, null, null, null)));
        when(recordService.updateRecord(anyLong(), anyLong(), any(), any())).thenReturn(new UpdateRecordResponse(1L));

        mockMvc.perform(multipart("/api/v1/records/1").file(requestPart)
                        .with(req -> { req.setMethod("PATCH"); return req; })
                        .header("X-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recordId").value(1L));
    }

    @Test
    void deleteRecord_성공_시_200을_반환한다() throws Exception {
        when(recordService.deleteRecord(anyLong(), anyLong())).thenReturn(new DeleteRecordResponse(1L));

        mockMvc.perform(delete("/api/v1/records/1").header("X-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recordId").value(1L));
    }

    @Test
    void getRecords_월이_1에서_12_사이가_아니면_400을_반환한다() throws Exception {
        mockMvc.perform(get("/api/v1/records").header("X-User-Id", 1L).param("year", "2026").param("month", "13"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/records").header("X-User-Id", 1L).param("year", "2026").param("month", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getRecords_page가_1보다_작으면_400을_반환한다() throws Exception {
        mockMvc.perform(get("/api/v1/records").header("X-User-Id", 1L).param("page", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getRecords_size가_100보다_크면_400을_반환한다() throws Exception {
        mockMvc.perform(get("/api/v1/records").header("X-User-Id", 1L).param("size", "101"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 기록의_제목이나_장소가_255자를_넘으면_400을_반환한다() throws Exception {
        String tooLong = "가".repeat(256);
        String createJson = """
                {"userExplorationId": 1, "title": "%s", "visitedDate": "2025-06-01", "rating": 4, "emotionCode": "HAPPY", "placeName": "%s", "content": "내용"}
                """;

        send(HttpMethod.POST, "/api/v1/records", createJson.formatted(tooLong, "한강")).andExpect(status().isBadRequest());
        send(HttpMethod.POST, "/api/v1/records", createJson.formatted("제목", tooLong)).andExpect(status().isBadRequest());
        send(HttpMethod.PATCH, "/api/v1/records/1", "{\"title\": \"%s\"}".formatted(tooLong)).andExpect(status().isBadRequest());
        send(HttpMethod.PATCH, "/api/v1/records/1", "{\"placeName\": \"%s\"}".formatted(tooLong)).andExpect(status().isBadRequest());
    }

    @Test
    void 기록의_제목과_장소는_255자까지_쓸_수_있다() throws Exception {
        String longest = "가".repeat(255);

        send(HttpMethod.PATCH, "/api/v1/records/1", "{\"title\": \"%s\", \"placeName\": \"%s\"}".formatted(longest, longest))
                .andExpect(status().isOk());
    }

    @Test
    void 기록을_수정할_때_제목이나_내용이_빈칸이면_400을_반환한다() throws Exception {
        send(HttpMethod.PATCH, "/api/v1/records/1", "{\"title\": \"   \"}").andExpect(status().isBadRequest());
        send(HttpMethod.PATCH, "/api/v1/records/1", "{\"content\": \"\"}").andExpect(status().isBadRequest());
    }

    @Test
    void 기록을_수정할_때_제목과_내용을_안_보내거나_여러_줄로_보내도_된다() throws Exception {
        send(HttpMethod.PATCH, "/api/v1/records/1", "{\"rating\": 3}").andExpect(status().isOk());
        send(HttpMethod.PATCH, "/api/v1/records/1", "{\"content\": \"첫 줄\\n\\n둘째 줄\"}").andExpect(status().isOk());
    }

    @Test
    void 방문_날짜가_미래면_400을_반환하고_오늘은_된다() throws Exception {
        String createJson = """
                {"userExplorationId": 1, "title": "제목", "visitedDate": "%s", "rating": 4, "emotionCode": "HAPPY", "content": "내용"}
                """;
        String updateJson = "{\"visitedDate\": \"%s\"}";

        send(HttpMethod.POST, "/api/v1/records", createJson.formatted(LocalDate.now().plusDays(2))).andExpect(status().isBadRequest());
        send(HttpMethod.PATCH, "/api/v1/records/1", updateJson.formatted(LocalDate.now().plusDays(2))).andExpect(status().isBadRequest());
        send(HttpMethod.POST, "/api/v1/records", createJson.formatted(LocalDate.now())).andExpect(status().isCreated());
        send(HttpMethod.PATCH, "/api/v1/records/1", updateJson.formatted(LocalDate.now())).andExpect(status().isOk());
    }

    private ResultActions send(HttpMethod method, String url, String json) throws Exception {
        MockMultipartFile requestPart = new MockMultipartFile("request", "", MediaType.APPLICATION_JSON_VALUE, json.getBytes(StandardCharsets.UTF_8));
        return mockMvc.perform(multipart(method, url).file(requestPart).header("X-User-Id", 1L));
    }
}
