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
import com.jian.hobbyadventure.infra.sqs.ExplorationViewEventPublisher;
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

        List<Exploration> explorations;
        long totalElements;

        if (categoryId == null) {
            explorations = explorationMapper.findAll(size, offset);
            totalElements = explorationMapper.countAll();
        } else {
            if (!categoryNameById.containsKey(categoryId)) {
                throw new BusinessException(ErrorCode.NOT_FOUND);
            }
            explorations = explorationMapper.findAllByCategoryId(categoryId, size, offset);
            totalElements = explorationMapper.countByCategoryId(categoryId);
        }

        List<ExplorationListItemResponse> data = explorations.stream()
                .map(e -> ExplorationListItemResponse.from(e, categoryNameById.get(e.getCategoryId()), resolveThumbnailUrl(e, ImageSize.LIST)))
                .toList();

        return PageResponse.of(data, PageMeta.of(page, size, totalElements));
    }

    public ExplorationDetailResponse getExploration(Long id) {
        Exploration exploration = explorationMapper.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        Category category = categoryMapper.findById(exploration.getCategoryId());
        viewEventPublisher.publish(id);
        return ExplorationDetailResponse.from(exploration, category.getName(), resolveThumbnailUrl(exploration, ImageSize.DETAIL));
    }

    public StartExplorationResponse startExploration(Long explorationId, Long userId) {
        explorationMapper.findById(explorationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        if (!userMapper.existsById(userId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }

        UserExploration userExploration = UserExploration.create(userId, explorationId);
        userExplorationMapper.insert(userExploration);
        return new StartExplorationResponse(userExploration.getId());
    }

    private String resolveThumbnailUrl(Exploration exploration, ImageSize size) {
        return exploration.getThumbnailUrl() != null
                ? imageService.generatePublicCloudFrontUrl(exploration.getThumbnailUrl(), size)
                : null;
    }
}
