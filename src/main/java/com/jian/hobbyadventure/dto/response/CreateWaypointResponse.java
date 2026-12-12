package com.jian.hobbyadventure.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CreateWaypointResponse {

    private final Long waypointId;

    public static CreateWaypointResponse of(Long waypointId) {
        return new CreateWaypointResponse(waypointId);
    }
}
