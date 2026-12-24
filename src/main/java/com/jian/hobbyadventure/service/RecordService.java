package com.jian.hobbyadventure.service;

import com.jian.hobbyadventure.common.exception.BusinessException;
import com.jian.hobbyadventure.common.exception.ErrorCode;
import com.jian.hobbyadventure.common.response.PageMeta;
import com.jian.hobbyadventure.common.response.PageResponse;
import com.jian.hobbyadventure.domain.Category;
import com.jian.hobbyadventure.domain.Exploration;
import com.jian.hobbyadventure.domain.ExplorationStatus;
import com.jian.hobbyadventure.domain.ImageSize;
import com.jian.hobbyadventure.domain.Record;
import com.jian.hobbyadventure.domain.RecordImage;
import com.jian.hobbyadventure.domain.UserExploration;
import com.jian.hobbyadventure.dto.request.CreateRecordRequest;
import com.jian.hobbyadventure.dto.request.UpdateRecordRequest;
import com.jian.hobbyadventure.dto.response.CreateRecordResponse;
import com.jian.hobbyadventure.dto.response.DeleteRecordResponse;
import com.jian.hobbyadventure.dto.response.RecordArchiveCountResponse;
import com.jian.hobbyadventure.dto.response.RecordDetailResponse;
import com.jian.hobbyadventure.dto.response.RecordImageResponse;
import com.jian.hobbyadventure.dto.response.RecordListItemResponse;
import com.jian.hobbyadventure.dto.response.UpdateRecordResponse;
import com.jian.hobbyadventure.infra.image.ImageService;
import com.jian.hobbyadventure.repository.condition.UserExplorationCondition;
import com.jian.hobbyadventure.repository.mapper.CategoryMapper;
import com.jian.hobbyadventure.repository.mapper.ExplorationMapper;
import com.jian.hobbyadventure.repository.mapper.RecordImageMapper;
import com.jian.hobbyadventure.repository.mapper.RecordMapper;
import com.jian.hobbyadventure.repository.mapper.UserExplorationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecordService {

    private static final int MAX_IMAGE_COUNT = 10;
    private static final int FIRST_IMAGE_ORDER = 1;
    private static final List<Long> NO_FILTER = null;

    private final RecordMapper recordMapper;
    private final RecordImageMapper recordImageMapper;
    private final UserExplorationMapper userExplorationMapper;
    private final ExplorationMapper explorationMapper;
    private final CategoryMapper categoryMapper;
    private final ImageService imageService;

    @Transactional
    public CreateRecordResponse createRecord(Long userId, CreateRecordRequest request, List<MultipartFile> images) {
        if (images != null && images.size() > MAX_IMAGE_COUNT) {
            throw new BusinessException(ErrorCode.IMAGE_LIMIT_EXCEEDED);
        }

        UserExploration userExploration = getUserExploration(request.getUserExplorationId());
        validateOwner(userExploration, userId);

        if (userExploration.getStatus() != ExplorationStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.INVALID_STATE);
        }

        if (recordMapper.existsByUserExplorationId(userExploration.getId())) {
            throw new BusinessException(ErrorCode.DUPLICATED);
        }

        Record record = Record.create(
                userExploration.getId(),
                request.getTitle(),
                request.getVisitedDate(),
                request.getRating(),
                request.getEmotionCode(),
                request.getPlaceName(),
                request.getContent()
        );

        try {
            recordMapper.insert(record);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.DUPLICATED);
        }

        if (images != null && !images.isEmpty()) {
            saveRecordImages(record.getId(), images, FIRST_IMAGE_ORDER);
        }

        return CreateRecordResponse.of(record.getId());
    }

    public PageResponse<RecordListItemResponse> getRecords(Long userId, Long categoryId, Integer year, Integer month, int page, int size) {
        if (year == null && month != null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }

        List<UserExploration> userExplorations = getCompletedUserExplorations(userId, categoryId);
        if (userExplorations.isEmpty()) {
            return PageResponse.of(List.of(), PageMeta.of(page, size, 0));
        }

        List<Long> userExplorationIds = userExplorations.stream().map(UserExploration::getId).toList();

        long totalElements = recordMapper.count(userExplorationIds, year, month);
        if (totalElements == 0) {
            return PageResponse.of(List.of(), PageMeta.of(page, size, 0));
        }

        int offset = (page - 1) * size;
        List<Record> records = recordMapper.findPage(userExplorationIds, year, month, size, offset);
        if (records.isEmpty()) {
            return PageResponse.of(List.of(), PageMeta.of(page, size, totalElements));
        }

        return PageResponse.of(getListItems(records, userExplorations), PageMeta.of(page, size, totalElements));
    }

    public List<RecordArchiveCountResponse> getArchiveCounts(Long userId, Long categoryId) {
        List<UserExploration> userExplorations = getCompletedUserExplorations(userId, categoryId);
        if (userExplorations.isEmpty()) {
            return List.of();
        }

        List<Long> userExplorationIds = userExplorations.stream().map(UserExploration::getId).toList();

        return recordMapper.countRecordsPerMonth(userExplorationIds).stream()
                .map(row -> RecordArchiveCountResponse.of(row.getMonth(), row.getCount()))
                .toList();
    }

    public RecordDetailResponse getRecord(Long userId, Long recordId) {
        Record record = recordMapper.findById(recordId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        UserExploration userExploration = getUserExploration(record.getUserExplorationId());
        validateOwner(userExploration, userId);

        Exploration exploration = explorationMapper.findById(userExploration.getExplorationId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        Category category = categoryMapper.findById(exploration.getCategoryId());

        List<RecordImageResponse> images = recordImageMapper.findAllByRecordId(recordId).stream()
                .map(image -> RecordImageResponse.from(image, imageService.generateSignedCloudFrontUrl(image.getImageUrl(), ImageSize.DETAIL)))
                .toList();

        return RecordDetailResponse.from(record, userExploration, exploration, category.getName(), images);
    }

    @Transactional
    public UpdateRecordResponse updateRecord(Long userId, Long recordId, UpdateRecordRequest request, List<MultipartFile> newImages) {
        Record record = recordMapper.findByIdForUpdate(recordId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        UserExploration userExploration = getUserExploration(record.getUserExplorationId());
        validateOwner(userExploration, userId);

        List<RecordImage> currentImages = recordImageMapper.findAllByRecordId(recordId);
        List<Long> deleteImageIds = request.getDeleteImageIds() != null
                ? request.getDeleteImageIds().stream().distinct().toList()
                : List.of();
        int newImageCount = newImages != null ? newImages.size() : 0;

        Map<Long, RecordImage> currentImageById = currentImages.stream()
                .collect(Collectors.toMap(RecordImage::getId, image -> image));
        for (Long imageId : deleteImageIds) {
            if (!currentImageById.containsKey(imageId)) {
                throw new BusinessException(ErrorCode.NOT_FOUND);
            }
        }

        int resultingImageCount = currentImages.size() - deleteImageIds.size() + newImageCount;
        if (resultingImageCount > MAX_IMAGE_COUNT) {
            throw new BusinessException(ErrorCode.IMAGE_LIMIT_EXCEEDED);
        }

        if (request.getTitle() != null) record.setTitle(request.getTitle());
        if (request.getVisitedDate() != null) record.setVisitedDate(request.getVisitedDate());
        if (request.getRating() != null) record.setRating(request.getRating());
        if (request.getEmotionCode() != null) record.setEmotionCode(request.getEmotionCode());
        if (request.getContent() != null) record.setContent(request.getContent());
        // placeName: 빈 문자열로 전달하면 null(삭제), 값이 있으면 업데이트, null이면 변경 없음
        if (request.getPlaceName() != null) {
            record.setPlaceName(request.getPlaceName().isBlank() ? null : request.getPlaceName());
        }

        recordMapper.update(record);

        if (newImageCount > 0) {
            int maxRemainingOrder = currentImages.stream()
                    .filter(image -> !deleteImageIds.contains(image.getId()))
                    .mapToInt(RecordImage::getImageOrder)
                    .max()
                    .orElse(0);
            saveRecordImages(recordId, newImages, maxRemainingOrder + 1);
        }

        if (!deleteImageIds.isEmpty()) {
            List<String> deleteImageKeys = deleteImageIds.stream()
                    .map(id -> currentImageById.get(id).getImageUrl())
                    .toList();
            recordImageMapper.deleteByIds(deleteImageIds);
            imageService.deleteImages(deleteImageKeys);
        }

        return UpdateRecordResponse.of(recordId);
    }

    @Transactional
    public DeleteRecordResponse deleteRecord(Long userId, Long recordId) {
        Record record = recordMapper.findById(recordId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        UserExploration userExploration = getUserExploration(record.getUserExplorationId());
        validateOwner(userExploration, userId);

        List<String> imageKeys = recordImageMapper.findAllByRecordId(recordId).stream()
                .map(RecordImage::getImageUrl)
                .toList();

        recordImageMapper.deleteAllByRecordId(recordId);
        recordMapper.deleteById(recordId);
        imageService.deleteImages(imageKeys);

        return DeleteRecordResponse.of(recordId);
    }

    private List<RecordListItemResponse> getListItems(List<Record> records, List<UserExploration> userExplorations) {
        Map<Long, UserExploration> userExplorationById = userExplorations.stream()
                .collect(Collectors.toMap(UserExploration::getId, userExploration -> userExploration));

        List<Long> explorationIds = records.stream()
                .map(record -> userExplorationById.get(record.getUserExplorationId()).getExplorationId())
                .distinct()
                .toList();

        Map<Long, Exploration> explorationById = explorationMapper.findAllByIds(explorationIds).stream()
                .collect(Collectors.toMap(Exploration::getId, exploration -> exploration));

        Map<Long, String> categoryNameById = categoryMapper.findAll().stream()
                .collect(Collectors.toMap(Category::getCategoryId, Category::getName));

        Map<Long, String> thumbnailUrlByRecordId = getThumbnailUrls(records);

        return records.stream()
                .map(record -> {
                    UserExploration userExploration = userExplorationById.get(record.getUserExplorationId());
                    Exploration exploration = explorationById.get(userExploration.getExplorationId());
                    String categoryName = categoryNameById.get(exploration.getCategoryId());
                    String thumbnailUrl = thumbnailUrlByRecordId.get(record.getId());
                    return RecordListItemResponse.from(record, userExploration, exploration, categoryName, thumbnailUrl);
                })
                .toList();
    }

    private Map<Long, String> getThumbnailUrls(List<Record> records) {
        List<Long> recordIds = records.stream().map(Record::getId).toList();
        Map<Long, String> thumbnailUrlByRecordId = new HashMap<>();
        for (RecordImage image : recordImageMapper.findFirstPerRecord(recordIds)) {
            String thumbnailUrl = imageService.generateSignedCloudFrontUrl(image.getImageUrl(), ImageSize.LIST);
            thumbnailUrlByRecordId.putIfAbsent(image.getRecordId(), thumbnailUrl);
        }
        return thumbnailUrlByRecordId;
    }

    private List<UserExploration> getCompletedUserExplorations(Long userId, Long categoryId) {
        List<Long> explorationIds = resolveCategoryFilter(categoryId);
        return userExplorationMapper.findAll(UserExplorationCondition.completed(userId, explorationIds, NO_FILTER));
    }

    private List<Long> resolveCategoryFilter(Long categoryId) {
        if (categoryId == null) {
            return NO_FILTER;
        }
        return explorationMapper.findIdsByCategoryId(categoryId);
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

    private void saveRecordImages(Long recordId, List<MultipartFile> images, int startOrder) {
        List<String> imageKeys = imageService.uploadImages("records/" + recordId, images);
        List<RecordImage> recordImages = new ArrayList<>();
        for (int i = 0; i < imageKeys.size(); i++) {
            recordImages.add(RecordImage.create(recordId, imageKeys.get(i), startOrder + i));
        }
        recordImageMapper.insertAll(recordImages);
    }
}
