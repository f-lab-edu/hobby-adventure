package com.jian.hobbyadventure.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class DeleteWaypointResponse {

    private final Long waypointId;

    public static DeleteWaypointResponse of(Long waypointId) {
        return new DeleteWaypointResponse(waypointId);
    }
}
