package com.jian.hobbyadventure.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CreateRecordResponse {

    private final Long recordId;

    public static CreateRecordResponse of(Long recordId) {
        return new CreateRecordResponse(recordId);
    }
}
