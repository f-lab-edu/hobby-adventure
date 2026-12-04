package com.jian.hobbyadventure.dto.response;

import com.jian.hobbyadventure.domain.Exploration;
import com.jian.hobbyadventure.domain.ExplorationStatus;
import com.jian.hobbyadventure.domain.UserExploration;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class MyExplorationListItemResponse {

    private final Long userExplorationId;
    private final Long explorationId;
    private final String title;
    private final String thumbnailUrl;
    private final Long categoryId;
    private final String categoryName;
    private final String shortDescription;
    private final ExplorationStatus status;
    private final LocalDateTime startedAt;
    private final LocalDateTime completedAt;
    private final Boolean hasRecord;
    private final LocalDateTime lastWaypointCheckedAt;
    private final String lastWaypointMemo;
    private final String lastWaypointThumbnailUrl;
    private final RecordSummary record;

    public static MyExplorationListItemResponse from(UserExploration ue, Exploration e, String categoryName, String thumbnailUrl, Boolean hasRecord) {
        return from(ue, e, categoryName, thumbnailUrl, hasRecord, null, null);
    }

    public static MyExplorationListItemResponse from(UserExploration ue, Exploration e, String categoryName, String thumbnailUrl, Boolean hasRecord,
                                                     LastWaypointSummary lastWaypoint, RecordSummary record) {
        return new MyExplorationListItemResponse(
                ue.getId(),
                e.getId(),
                e.getTitle(),
                thumbnailUrl,
                e.getCategoryId(),
                categoryName,
                e.getShortDescription(),
                ue.getStatus(),
                ue.getCreatedAt(),
                ue.getCompletedAt(),
                hasRecord,
                lastWaypoint != null ? lastWaypoint.checkedAt() : null,
                lastWaypoint != null ? lastWaypoint.memo() : null,
                lastWaypoint != null ? lastWaypoint.thumbnailUrl() : null,
                record
        );
    }

    public record LastWaypointSummary(LocalDateTime checkedAt, String memo, String thumbnailUrl) {
    }

    public record RecordSummary(Long recordId, String title, String thumbnailUrl) {
    }
}
