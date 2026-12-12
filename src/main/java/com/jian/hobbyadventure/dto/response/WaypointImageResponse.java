package com.jian.hobbyadventure.dto.response;

import com.jian.hobbyadventure.domain.WaypointImage;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class WaypointImageResponse {

    private final Long imageId;
    private final String url;

    public static WaypointImageResponse from(WaypointImage waypointImage, String url) {
        return new WaypointImageResponse(waypointImage.getId(), url);
    }
}
