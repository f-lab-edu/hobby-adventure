package com.jian.hobbyadventure.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UpdateWaypointResponse {

    private final Long waypointId;

    public static UpdateWaypointResponse of(Long waypointId) {
        return new UpdateWaypointResponse(waypointId);
    }
}
