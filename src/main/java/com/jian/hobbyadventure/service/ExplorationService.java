package com.jian.hobbyadventure.service;

import com.jian.hobbyadventure.common.exception.BusinessException;
import com.jian.hobbyadventure.common.exception.ErrorCode;
import com.jian.hobbyadventure.domain.Category;
import com.jian.hobbyadventure.domain.Exploration;
import com.jian.hobbyadventure.domain.ImageSize;
import com.jian.hobbyadventure.domain.UserExploration;
import com.jian.hobbyadventure.dto.response.ExplorationDetailResponse;
import com.jian.hobbyadventure.dto.response.ExplorationListItemResponse;
import com.jian.hobbyadventure.common.response.PageMeta;
import com.jian.hobbyadventure.common.response.PageResponse;
import com.jian.hobbyadventure.dto.response.StartExplorationResponse;
import com.jian.hobbyadventure.infra.image.ImageService;
import com.jian.hobbyadventure.infra.viewcount.ExplorationViewEventPublisher;
import com.jian.hobbyadventure.repository.mapper.CategoryMapper;
import com.jian.hobbyadventure.repository.mapper.ExplorationMapper;
import com.jian.hobbyadventure.repository.mapper.UserExplorationMapper;
import com.jian.hobbyadventure.repository.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExplorationService {

    private final ExplorationMapper explorationMapper;
    private final CategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final UserExplorationMapper userExplorationMapper;
    private final ImageService imageService;
    private final ExplorationViewEventPublisher viewEventPublisher;

    public PageResponse<ExplorationListItemResponse> getExplorations(Long categoryId, int page, int size) {
        int offset = (page - 1) * size;

        Map<Long, String> categoryNameById = categoryMapper.findAll()
                .stream()
                .collect(Collectors.toMap(Category::getCategoryId, Category::getName));

        if (categoryId != null && !categoryNameById.containsKey(categoryId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }

        long totalElements = explorationMapper.count(categoryId);
        if (totalElements == 0) {
            return PageResponse.of(List.of(), PageMeta.of(page, size, 0));
        }
        List<Exploration> explorations = explorationMapper.findPage(categoryId, size, offset);

        List<ExplorationListItemResponse> explorationItems = explorations.stream()
                .map(e -> ExplorationListItemResponse.from(e, categoryNameById.get(e.getCategoryId()), resolveThumbnailUrl(e, ImageSize.LIST)))
                .toList();

        return PageResponse.of(explorationItems, PageMeta.of(page, size, totalElements));
    }

    public ExplorationDetailResponse getExploration(Long explorationId) {
        Exploration exploration = explorationMapper.findById(explorationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        Category category = categoryMapper.findById(exploration.getCategoryId());
        viewEventPublisher.publish(explorationId);
        return ExplorationDetailResponse.from(exploration, category.getName(), resolveThumbnailUrl(exploration, ImageSize.DETAIL));
    }

    public StartExplorationResponse startExploration(Long explorationId, Long userId) {
        if (!explorationMapper.existsById(explorationId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }

        if (!userMapper.existsById(userId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }

        UserExploration userExploration = UserExploration.create(userId, explorationId);
        userExplorationMapper.insert(userExploration);
        return StartExplorationResponse.of(userExploration.getId());
    }

    private String resolveThumbnailUrl(Exploration exploration, ImageSize size) {
        return exploration.getThumbnailUrl() != null
                ? imageService.generatePublicCloudFrontUrl(exploration.getThumbnailUrl(), size)
                : null;
    }
}
