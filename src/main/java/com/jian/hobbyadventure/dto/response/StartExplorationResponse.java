package com.jian.hobbyadventure.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class StartExplorationResponse {

    private final Long userExplorationId;

    public static StartExplorationResponse of(Long userExplorationId) {
        return new StartExplorationResponse(userExplorationId);
    }
}
