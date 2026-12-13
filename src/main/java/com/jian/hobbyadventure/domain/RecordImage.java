package com.jian.hobbyadventure.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RecordImage extends BaseEntity {

    private Long id;
    private Long recordId;
    private String imageUrl;
    private int imageOrder;

    public static RecordImage create(Long recordId, String imageUrl, int imageOrder) {
        RecordImage recordImage = new RecordImage();
        recordImage.setRecordId(recordId);
        recordImage.setImageUrl(imageUrl);
        recordImage.setImageOrder(imageOrder);
        return recordImage;
    }
}
