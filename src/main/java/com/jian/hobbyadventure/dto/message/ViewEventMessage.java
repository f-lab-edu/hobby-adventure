package com.jian.hobbyadventure.dto.message;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;

@Getter
public class ViewEventMessage {
    private final String viewEventId;
    private final Long explorationId;

    @JsonCreator
    private ViewEventMessage(String viewEventId, Long explorationId) {
        this.viewEventId = viewEventId;
        this.explorationId = explorationId;
    }

    public static ViewEventMessage of(String viewEventId, Long explorationId) {
        return new ViewEventMessage(viewEventId, explorationId);
    }
}
