package com.jian.hobbyadventure.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class DeleteRecordResponse {

    private final Long recordId;

    public static DeleteRecordResponse of(Long recordId) {
        return new DeleteRecordResponse(recordId);
    }
}
