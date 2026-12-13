package com.jian.hobbyadventure.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UpdateRecordResponse {

    private final Long recordId;

    public static UpdateRecordResponse of(Long recordId) {
        return new UpdateRecordResponse(recordId);
    }
}
