package com.jian.hobbyadventure.service;

import com.jian.hobbyadventure.common.response.PageMeta;
import com.jian.hobbyadventure.common.response.PageResponse;
import com.jian.hobbyadventure.domain.Category;
import com.jian.hobbyadventure.domain.Exploration;
import com.jian.hobbyadventure.domain.ExplorationStatus;
import com.jian.hobbyadventure.domain.ImageSize;
import com.jian.hobbyadventure.domain.Record;
import com.jian.hobbyadventure.domain.RecordImage;
import com.jian.hobbyadventure.domain.UserExploration;
import com.jian.hobbyadventure.domain.Waypoint;
import com.jian.hobbyadventure.domain.WaypointImage;
import com.jian.hobbyadventure.common.exception.BusinessException;
import com.jian.hobbyadventure.common.exception.ErrorCode;
import com.jian.hobbyadventure.dto.request.RecordExistenceFilter;
import com.jian.hobbyadventure.dto.response.CompleteExplorationResponse;
import com.jian.hobbyadventure.dto.response.MyExplorationDetailResponse;
import com.jian.hobbyadventure.dto.response.MyExplorationListItemResponse;
import com.jian.hobbyadventure.dto.response.MyExplorationListItemResponse.LastWaypointSummary;
import com.jian.hobbyadventure.dto.response.MyExplorationListItemResponse.RecordSummary;
import com.jian.hobbyadventure.infra.image.ImageService;
import com.jian.hobbyadventure.repository.condition.UserExplorationCondition;
import com.jian.hobbyadventure.repository.mapper.CategoryMapper;
import com.jian.hobbyadventure.repository.mapper.ExplorationMapper;
import com.jian.hobbyadventure.repository.mapper.RecordImageMapper;
import com.jian.hobbyadventure.repository.mapper.RecordMapper;
import com.jian.hobbyadventure.repository.mapper.UserExplorationMapper;
import com.jian.hobbyadventure.repository.mapper.WaypointImageMapper;
import com.jian.hobbyadventure.repository.mapper.WaypointMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MyExplorationService {

    private static final List<Long> NO_FILTER = null;

    private final UserExplorationMapper userExplorationMapper;
    private final ExplorationMapper explorationMapper;
    private final CategoryMapper categoryMapper;
    private final RecordMapper recordMapper;
    private final RecordImageMapper recordImageMapper;
    private final WaypointMapper waypointMapper;
    private final WaypointImageMapper waypointImageMapper;
    private final ImageService imageService;

    public PageResponse<MyExplorationListItemResponse> getMyExplorations(Long userId, ExplorationStatus status, Long categoryId, RecordExistenceFilter recordFilter, int page, int size) {
        List<Long> explorationIdsInCategory = resolveCategoryFilter(categoryId);

        return switch (status) {
            case STARTED -> getStartedExplorations(userId, explorationIdsInCategory, page, size);
            case COMPLETED -> getCompletedExplorations(userId, explorationIdsInCategory, recordFilter, page, size);
        };
    }

    public MyExplorationDetailResponse getMyExploration(Long userId, Long userExplorationId) {
        UserExploration userExploration = getUserExploration(userExplorationId);
        validateOwner(userExploration, userId);

        Exploration exploration = explorationMapper.findById(userExploration.getExplorationId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        Category category = categoryMapper.findById(exploration.getCategoryId());

        Long recordId = userExploration.getStatus() == ExplorationStatus.COMPLETED
                ? recordMapper.findByUserExplorationId(userExplorationId).map(Record::getId).orElse(null)
                : null;
        Boolean hasRecord = toHasRecord(userExploration.getStatus(), recordId != null);

        return MyExplorationDetailResponse.from(userExploration, exploration, category.getName(), resolveThumbnailUrl(exploration, ImageSize.DETAIL), hasRecord, recordId);
    }

    public CompleteExplorationResponse completeExploration(Long userId, Long userExplorationId) {
        UserExploration userExploration = getUserExploration(userExplorationId);
        validateOwner(userExploration, userId);

        if (userExplorationMapper.complete(userExplorationId) == 0) {
            throw new BusinessException(ErrorCode.INVALID_STATE);
        }

        return new CompleteExplorationResponse(userExplorationId);
    }

    private List<Long> resolveCategoryFilter(Long categoryId) {
        if (categoryId == null) {
            return NO_FILTER;
        }
        return explorationMapper.findIdsByCategoryId(categoryId);
    }

    private PageResponse<MyExplorationListItemResponse> getStartedExplorations(Long userId, List<Long> explorationIdsInCategory, int page, int size) {
        List<UserExploration> startedUserExplorations = userExplorationMapper.findAll(UserExplorationCondition.started(userId, explorationIdsInCategory));
        if (startedUserExplorations.isEmpty()) {
            return emptyPage(page, size);
        }

        Map<Long, Waypoint> lastWaypointByUserExplorationId = getLastWaypoints(startedUserExplorations.stream().map(UserExploration::getId).toList());

        List<UserExploration> sortedUserExplorations = sortByRecentWaypoint(startedUserExplorations, lastWaypointByUserExplorationId);

        int offset = (page - 1) * size;
        List<UserExploration> pageUserExplorations = sortedUserExplorations.stream().skip(offset).limit(size).toList();

        List<Waypoint> pageLastWaypoints = pageUserExplorations.stream()
                .map(ue -> lastWaypointByUserExplorationId.get(ue.getId()))
                .filter(Objects::nonNull)
                .toList();
        Map<Long, LastWaypointSummary> lastWaypointSummaryByUserExplorationId = getLastWaypointSummaries(pageLastWaypoints);

        Map<Long, RecordSummary> noRecords = Map.of();
        return PageResponse.of(getListItems(pageUserExplorations, lastWaypointSummaryByUserExplorationId, noRecords), PageMeta.of(page, size, startedUserExplorations.size()));
    }

    private List<UserExploration> sortByRecentWaypoint(List<UserExploration> userExplorations,
                                                       Map<Long, Waypoint> lastWaypointByUserExplorationId) {
        Comparator<UserExploration> rule = Comparator
                .comparing((UserExploration ue) -> {
                    Waypoint last = lastWaypointByUserExplorationId.get(ue.getId());
                    return last != null ? last.getCheckedAt() : ue.getCreatedAt();
                }, Comparator.reverseOrder())
                .thenComparing(UserExploration::getId, Comparator.reverseOrder());

        return userExplorations.stream().sorted(rule).toList();
    }

    private PageResponse<MyExplorationListItemResponse> getCompletedExplorations(Long userId, List<Long> explorationIdsInCategory, RecordExistenceFilter recordFilter, int page, int size) {
        List<Long> userExplorationIdsWithoutRecord = resolveRecordExistenceFilter(userId, recordFilter);

        UserExplorationCondition condition = UserExplorationCondition.completed(userId, explorationIdsInCategory, userExplorationIdsWithoutRecord);

        long totalElements = userExplorationMapper.count(condition);
        if (totalElements == 0) {
            return emptyPage(page, size);
        }

        int offset = (page - 1) * size;
        List<UserExploration> pageUserExplorations = userExplorationMapper.findPage(condition, size, offset);
        List<Long> pageUserExplorationIds = pageUserExplorations.stream().map(UserExploration::getId).toList();
        Map<Long, LastWaypointSummary> lastWaypointSummaryByUserExplorationId = getLastWaypointSummaries(getLastWaypoints(pageUserExplorationIds).values());
        Map<Long, RecordSummary> recordSummaryByUserExplorationId = getRecordSummaries(pageUserExplorationIds);

        return PageResponse.of(getListItems(pageUserExplorations, lastWaypointSummaryByUserExplorationId, recordSummaryByUserExplorationId), PageMeta.of(page, size, totalElements));
    }

    private List<Long> resolveRecordExistenceFilter(Long userId, RecordExistenceFilter recordFilter) {
        return switch (recordFilter) {
            case ALL -> NO_FILTER;
            case NO_RECORD -> getUserExplorationIdsWithoutRecord(userId);
        };
    }

    private List<Long> getUserExplorationIdsWithoutRecord(Long userId) {
        List<Long> completedUserExplorationIds = userExplorationMapper.findIds(userId, ExplorationStatus.COMPLETED);
        if (completedUserExplorationIds.isEmpty()) {
            return List.of();
        }
        Set<Long> userExplorationIdsWithRecord = new HashSet<>(recordMapper.findUserExplorationIdsWithRecord(completedUserExplorationIds));
        return completedUserExplorationIds.stream().filter(id -> !userExplorationIdsWithRecord.contains(id)).toList();
    }

    private Map<Long, RecordSummary> getRecordSummaries(List<Long> userExplorationIds) {
        if (userExplorationIds.isEmpty()) {
            return Map.of();
        }

        List<Record> records = recordMapper.findPerUserExploration(userExplorationIds);
        if (records.isEmpty()) {
            return Map.of();
        }

        List<Long> recordIds = records.stream().map(Record::getId).toList();
        Map<Long, String> thumbnailUrlByRecordId = recordImageMapper.findFirstPerRecord(recordIds).stream()
                .collect(Collectors.toMap(
                        RecordImage::getRecordId,
                        image -> imageService.generateSignedCloudFrontUrl(image.getImageUrl(), ImageSize.LIST),
                        (first, second) -> first));

        return records.stream()
                .collect(Collectors.toMap(Record::getUserExplorationId,
                        r -> new RecordSummary(r.getId(), r.getTitle(), thumbnailUrlByRecordId.get(r.getId()))));
    }

    private PageResponse<MyExplorationListItemResponse> emptyPage(int page, int size) {
        return PageResponse.of(List.of(), PageMeta.of(page, size, 0));
    }

    private Map<Long, Waypoint> getLastWaypoints(List<Long> userExplorationIds) {
        if (userExplorationIds.isEmpty()) {
            return Map.of();
        }

        return waypointMapper.findLastPerUserExploration(userExplorationIds).stream()
                .collect(Collectors.toMap(Waypoint::getUserExplorationId, w -> w));
    }

    private Map<Long, LastWaypointSummary> getLastWaypointSummaries(Collection<Waypoint> lastWaypoints) {
        if (lastWaypoints.isEmpty()) {
            return Map.of();
        }

        List<Long> waypointIds = lastWaypoints.stream().map(Waypoint::getId).toList();
        Map<Long, String> thumbnailUrlByWaypointId = waypointImageMapper.findFirstPerWaypoint(waypointIds).stream()
                .collect(Collectors.toMap(
                        WaypointImage::getWaypointId,
                        image -> imageService.generateSignedCloudFrontUrl(image.getImageUrl(), ImageSize.LIST),
                        (first, second) -> first));

        return lastWaypoints.stream()
                .collect(Collectors.toMap(Waypoint::getUserExplorationId,
                        w -> new LastWaypointSummary(w.getCheckedAt(), w.getMemo(), thumbnailUrlByWaypointId.get(w.getId()))));
    }

    private List<MyExplorationListItemResponse> getListItems(List<UserExploration> pageUserExplorations,
                                                             Map<Long, LastWaypointSummary> lastWaypointSummaryByUserExplorationId,
                                                             Map<Long, RecordSummary> recordSummaryByUserExplorationId) {
        List<Long> explorationIds = pageUserExplorations.stream().map(UserExploration::getExplorationId).toList();
        Map<Long, Exploration> explorationById = explorationIds.isEmpty() ? Map.of() :
                explorationMapper.findAllByIds(explorationIds).stream().collect(Collectors.toMap(Exploration::getId, e -> e));

        Map<Long, String> categoryNameById = categoryMapper.findAll().stream()
                .collect(Collectors.toMap(Category::getCategoryId, Category::getName));

        return pageUserExplorations.stream()
                .map(ue -> {
                    Exploration e = explorationById.get(ue.getExplorationId());
                    String categoryName = categoryNameById.get(e.getCategoryId());
                    return MyExplorationListItemResponse.from(ue, e, categoryName, resolveThumbnailUrl(e, ImageSize.LIST),
                            lastWaypointSummaryByUserExplorationId.get(ue.getId()), recordSummaryByUserExplorationId.get(ue.getId()));
                })
                .toList();
    }

    private UserExploration getUserExploration(Long userExplorationId) {
        return userExplorationMapper.findById(userExplorationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private void validateOwner(UserExploration userExploration, Long userId) {
        if (!userExploration.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }

    private Boolean toHasRecord(ExplorationStatus status, boolean recordExists) {
        return status == ExplorationStatus.COMPLETED ? recordExists : null;
    }

    private String resolveThumbnailUrl(Exploration exploration, ImageSize size) {
        return exploration.getThumbnailUrl() != null
                ? imageService.generatePublicCloudFrontUrl(exploration.getThumbnailUrl(), size)
                : null;
    }
}
