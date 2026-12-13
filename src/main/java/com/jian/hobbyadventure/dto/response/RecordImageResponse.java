package com.jian.hobbyadventure.dto.response;

import com.jian.hobbyadventure.domain.RecordImage;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RecordImageResponse {

    private final Long imageId;
    private final String url;

    public static RecordImageResponse from(RecordImage recordImage, String url) {
        return new RecordImageResponse(recordImage.getId(), url);
    }
}
