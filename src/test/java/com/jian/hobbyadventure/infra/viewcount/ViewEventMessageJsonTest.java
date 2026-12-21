package com.jian.hobbyadventure.infra.viewcount;

import com.jian.hobbyadventure.dto.message.ViewEventMessage;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class ViewEventMessageJsonTest {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void 보낸_메시지를_워커가_그대로_읽는다() {
        ViewEventMessage sent = ViewEventMessage.of("event-1", 7L);

        String json = jsonMapper.writeValueAsString(sent);
        ViewEventMessage received = jsonMapper.readValue(json, ViewEventMessage.class);

        assertThat(received.getViewEventId()).isEqualTo("event-1");
        assertThat(received.getExplorationId()).isEqualTo(7L);
    }
}
