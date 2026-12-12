package com.jian.hobbyadventure.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class WaypointImage extends BaseEntity {

    private Long id;
    private Long waypointId;
    private String imageUrl;
    private int imageOrder;

    public static WaypointImage create(Long waypointId, String imageUrl, int imageOrder) {
        WaypointImage waypointImage = new WaypointImage();
        waypointImage.setWaypointId(waypointId);
        waypointImage.setImageUrl(imageUrl);
        waypointImage.setImageOrder(imageOrder);
        return waypointImage;
    }
}
