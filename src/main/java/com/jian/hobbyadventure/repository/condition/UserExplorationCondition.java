package com.jian.hobbyadventure.repository.condition;

import com.jian.hobbyadventure.domain.ExplorationStatus;
import lombok.Getter;

import java.util.List;

@Getter
public class UserExplorationCondition {

    private final Long userId;
    private final ExplorationStatus status;
    private final List<Long> explorationIds;
    private final List<Long> userExplorationIds;

    private UserExplorationCondition(Long userId, ExplorationStatus status,
                                     List<Long> explorationIds, List<Long> userExplorationIds) {
        this.userId = userId;
        this.status = status;
        this.explorationIds = explorationIds;
        this.userExplorationIds = userExplorationIds;
    }

    public static UserExplorationCondition started(Long userId, List<Long> explorationIds) {
        return new UserExplorationCondition(userId, ExplorationStatus.STARTED, explorationIds, null);
    }

    public static UserExplorationCondition completed(Long userId, List<Long> explorationIds, List<Long> userExplorationIds) {
        return new UserExplorationCondition(userId, ExplorationStatus.COMPLETED, explorationIds, userExplorationIds);
    }
}
