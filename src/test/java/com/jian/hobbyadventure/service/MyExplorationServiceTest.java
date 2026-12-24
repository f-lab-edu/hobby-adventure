package com.jian.hobbyadventure.service;

import com.jian.hobbyadventure.common.exception.BusinessException;
import com.jian.hobbyadventure.common.exception.ErrorCode;
import com.jian.hobbyadventure.common.response.PageResponse;
import com.jian.hobbyadventure.domain.Category;
import com.jian.hobbyadventure.domain.Exploration;
import com.jian.hobbyadventure.domain.ExplorationStatus;
import com.jian.hobbyadventure.domain.ImageSize;
import com.jian.hobbyadventure.domain.Record;
import com.jian.hobbyadventure.domain.RecordImage;
import com.jian.hobbyadventure.domain.UserExploration;
import com.jian.hobbyadventure.domain.Waypoint;
import com.jian.hobbyadventure.dto.request.RecordExistenceFilter;
import com.jian.hobbyadventure.dto.response.CompleteExplorationResponse;
import com.jian.hobbyadventure.dto.response.MyExplorationDetailResponse;
import com.jian.hobbyadventure.dto.response.MyExplorationListItemResponse;
import com.jian.hobbyadventure.infra.image.ImageService;
import com.jian.hobbyadventure.repository.condition.UserExplorationCondition;
import com.jian.hobbyadventure.repository.mapper.CategoryMapper;
import com.jian.hobbyadventure.repository.mapper.ExplorationMapper;
import com.jian.hobbyadventure.repository.mapper.RecordImageMapper;
import com.jian.hobbyadventure.repository.mapper.RecordMapper;
import com.jian.hobbyadventure.repository.mapper.UserExplorationMapper;
import com.jian.hobbyadventure.repository.mapper.WaypointImageMapper;
import com.jian.hobbyadventure.repository.mapper.WaypointMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MyExplorationServiceTest {

    @Mock
    private UserExplorationMapper userExplorationMapper;
    @Mock
    private ExplorationMapper explorationMapper;
    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private RecordMapper recordMapper;
    @Mock
    private RecordImageMapper recordImageMapper;
    @Mock
    private WaypointMapper waypointMapper;
    @Mock
    private WaypointImageMapper waypointImageMapper;
    @Mock
    private ImageService imageService;

    @InjectMocks
    private MyExplorationService myExplorationService;

    private UserExploration createUserExploration(Long id, Long userId, Long explorationId, ExplorationStatus status) {
        UserExploration ue = new UserExploration();
        ue.setId(id);
        ue.setUserId(userId);
        ue.setExplorationId(explorationId);
        ue.setStatus(status);
        ue.setCreatedAt(LocalDateTime.now());
        if (status == ExplorationStatus.COMPLETED) {
            ue.setCompletedAt(LocalDateTime.now());
        }
        return ue;
    }

    private Exploration createExploration(Long id, Long categoryId) {
        Exploration e = new Exploration();
        e.setId(id);
        e.setCategoryId(categoryId);
        e.setTitle("탐험 제목");
        e.setThumbnailUrl("explorations/test.jpg");
        e.setShortDescription("짧은 설명");
        return e;
    }

    private Category createCategory(Long id, String name) {
        Category c = new Category();
        c.setCategoryId(id);
        c.setName(name);
        return c;
    }

    @Test
    void getMyExplorations_categoryId가_null이면_전체_목록을_반환한다() {
        UserExploration ue = createUserExploration(1L, 1L, 10L, ExplorationStatus.STARTED);
        Exploration e = createExploration(10L, 1L);
        when(userExplorationMapper.findAll(any())).thenReturn(List.of(ue));
        when(explorationMapper.findAllByIds(any())).thenReturn(List.of(e));
        when(categoryMapper.findAll()).thenReturn(List.of(createCategory(1L, "운동")));

        PageResponse<MyExplorationListItemResponse> result = myExplorationService.getMyExplorations(1L, ExplorationStatus.STARTED, null, RecordExistenceFilter.ALL, 1, 10);

        assertThat(result.getData()).hasSize(1);
        assertThat(result.getData().get(0).getCategoryName()).isEqualTo("운동");
        assertThat(result.getMeta().getTotalElements()).isEqualTo(1);
        verify(userExplorationMapper, never()).count(any());
    }

    @Test
    void getMyExplorations_categoryId가_있으면_해당_카테고리만_반환한다() {
        UserExploration ue = createUserExploration(1L, 1L, 10L, ExplorationStatus.STARTED);
        Exploration e = createExploration(10L, 1L);
        when(explorationMapper.findIdsByCategoryId(1L)).thenReturn(List.of(10L));
        when(userExplorationMapper.findAll(any())).thenReturn(List.of(ue));
        when(explorationMapper.findAllByIds(any())).thenReturn(List.of(e));
        when(categoryMapper.findAll()).thenReturn(List.of(createCategory(1L, "운동")));

        PageResponse<MyExplorationListItemResponse> result = myExplorationService.getMyExplorations(1L, ExplorationStatus.STARTED, 1L, RecordExistenceFilter.ALL, 1, 10);

        assertThat(result.getData()).hasSize(1);
        verify(recordMapper, never()).findPerUserExploration(any());
    }

    @Test
    void getMyExplorations_진행중은_잘린_카드의_사진은_조회하지_않는다() {
        UserExploration recent = createUserExploration(1L, 1L, 10L, ExplorationStatus.STARTED);
        UserExploration old = createUserExploration(2L, 1L, 10L, ExplorationStatus.STARTED);
        Waypoint recentWaypoint = Waypoint.create(1L, "최근", "한강", LocalDateTime.now());
        recentWaypoint.setId(11L);
        Waypoint oldWaypoint = Waypoint.create(2L, "예전", "한강", LocalDateTime.now().minusDays(3));
        oldWaypoint.setId(22L);
        when(userExplorationMapper.findAll(any())).thenReturn(List.of(old, recent));
        when(waypointMapper.findLastPerUserExploration(any())).thenReturn(List.of(recentWaypoint, oldWaypoint));
        when(waypointImageMapper.findFirstPerWaypoint(List.of(11L))).thenReturn(List.of());
        when(explorationMapper.findAllByIds(any())).thenReturn(List.of(createExploration(10L, 1L)));
        when(categoryMapper.findAll()).thenReturn(List.of(createCategory(1L, "운동")));

        PageResponse<MyExplorationListItemResponse> result = myExplorationService.getMyExplorations(1L, ExplorationStatus.STARTED, null, RecordExistenceFilter.ALL, 1, 1);

        assertThat(result.getData()).hasSize(1);
        assertThat(result.getData().get(0).getLastWaypoint().memo()).isEqualTo("최근");
        assertThat(result.getMeta().getTotalElements()).isEqualTo(2);
        verify(waypointImageMapper).findFirstPerWaypoint(List.of(11L));
    }

    @Test
    void getMyExplorations_탐험이_없는_카테고리를_고르면_빈목록을_반환한다() {
        when(explorationMapper.findIdsByCategoryId(5L)).thenReturn(List.of());

        PageResponse<MyExplorationListItemResponse> result = myExplorationService.getMyExplorations(1L, ExplorationStatus.STARTED, 5L, RecordExistenceFilter.ALL, 1, 10);

        assertThat(result.getData()).isEmpty();
        ArgumentCaptor<UserExplorationCondition> captor = ArgumentCaptor.forClass(UserExplorationCondition.class);
        verify(userExplorationMapper).findAll(captor.capture());
        UserExplorationCondition condition = captor.getValue();
        assertThat(condition.getStatus()).isEqualTo(ExplorationStatus.STARTED);
        assertThat(condition.getExplorationIds()).isEmpty();
        assertThat(condition.getUserExplorationIds()).isNull();
    }

    @Test
    void getMyExplorations_NO_RECORD면_기록없는_completed만_반환한다() {
        UserExploration ue = createUserExploration(2L, 1L, 10L, ExplorationStatus.COMPLETED);
        Exploration e = createExploration(10L, 1L);
        when(userExplorationMapper.findIds(1L, ExplorationStatus.COMPLETED)).thenReturn(List.of(1L, 2L));
        when(recordMapper.findUserExplorationIdsWithRecord(List.of(1L, 2L))).thenReturn(List.of(1L));
        when(userExplorationMapper.findPage(any(), anyInt(), anyInt())).thenReturn(List.of(ue));
        when(userExplorationMapper.count(any())).thenReturn(1L);
        when(explorationMapper.findAllByIds(any())).thenReturn(List.of(e));
        when(categoryMapper.findAll()).thenReturn(List.of(createCategory(1L, "운동")));
        when(recordMapper.findPerUserExploration(List.of(2L))).thenReturn(List.of());

        PageResponse<MyExplorationListItemResponse> result =
                myExplorationService.getMyExplorations(1L, ExplorationStatus.COMPLETED, null, RecordExistenceFilter.NO_RECORD, 1, 10);

        assertThat(result.getData()).hasSize(1);
        ArgumentCaptor<UserExplorationCondition> captor = ArgumentCaptor.forClass(UserExplorationCondition.class);
        verify(userExplorationMapper).findPage(captor.capture(), eq(10), eq(0));
        UserExplorationCondition condition = captor.getValue();
        assertThat(condition.getStatus()).isEqualTo(ExplorationStatus.COMPLETED);
        assertThat(condition.getExplorationIds()).isNull();
        assertThat(condition.getUserExplorationIds()).containsExactly(2L);
    }

    @Test
    void getMyExplorations_NO_RECORD인데_전부_기록있으면_빈목록을_반환한다() {
        when(userExplorationMapper.findIds(1L, ExplorationStatus.COMPLETED)).thenReturn(List.of(1L));
        when(recordMapper.findUserExplorationIdsWithRecord(List.of(1L))).thenReturn(List.of(1L));

        PageResponse<MyExplorationListItemResponse> result =
                myExplorationService.getMyExplorations(1L, ExplorationStatus.COMPLETED, null, RecordExistenceFilter.NO_RECORD, 1, 10);

        assertThat(result.getData()).isEmpty();
        assertThat(result.getMeta().getTotalElements()).isZero();
        verify(userExplorationMapper, never()).findPage(any(), anyInt(), anyInt());
    }

    @Test
    void getMyExplorations_COMPLETED도_마지막_여정_정보를_채운다() {
        UserExploration ue = createUserExploration(2L, 1L, 10L, ExplorationStatus.COMPLETED);
        Exploration e = createExploration(10L, 1L);
        Waypoint waypoint = Waypoint.create(2L, "완주함, 뿌듯했다", "한강공원", LocalDateTime.now());
        when(userExplorationMapper.findPage(any(), anyInt(), anyInt())).thenReturn(List.of(ue));
        when(userExplorationMapper.count(any())).thenReturn(1L);
        when(explorationMapper.findAllByIds(any())).thenReturn(List.of(e));
        when(categoryMapper.findAll()).thenReturn(List.of(createCategory(1L, "운동")));
        when(waypointMapper.findLastPerUserExploration(List.of(2L))).thenReturn(List.of(waypoint));
        when(recordMapper.findPerUserExploration(List.of(2L))).thenReturn(List.of());
        when(waypointImageMapper.findFirstPerWaypoint(any())).thenReturn(List.of());

        PageResponse<MyExplorationListItemResponse> result =
                myExplorationService.getMyExplorations(1L, ExplorationStatus.COMPLETED, null, RecordExistenceFilter.ALL, 1, 10);

        assertThat(result.getData()).hasSize(1);
        assertThat(result.getData().get(0).getLastWaypoint().memo()).isEqualTo("완주함, 뿌듯했다");
        assertThat(result.getData().get(0).getLastWaypoint().checkedAt()).isNotNull();
    }

    @Test
    void getMyExplorations_COMPLETED는_카드마다_기록_정보를_채운다() {
        UserExploration ue = createUserExploration(2L, 1L, 10L, ExplorationStatus.COMPLETED);
        Exploration e = createExploration(10L, 1L);
        Record record = new Record();
        record.setId(7L);
        record.setUserExplorationId(2L);
        record.setTitle("첫 완주");
        RecordImage firstImage = new RecordImage();
        firstImage.setRecordId(7L);
        firstImage.setImageUrl("records/7/a.jpg");
        when(userExplorationMapper.findPage(any(), anyInt(), anyInt())).thenReturn(List.of(ue));
        when(userExplorationMapper.count(any())).thenReturn(1L);
        when(explorationMapper.findAllByIds(any())).thenReturn(List.of(e));
        when(categoryMapper.findAll()).thenReturn(List.of(createCategory(1L, "운동")));
        when(recordMapper.findPerUserExploration(List.of(2L))).thenReturn(List.of(record));
        when(recordImageMapper.findFirstPerRecord(List.of(7L))).thenReturn(List.of(firstImage));
        when(imageService.generateSignedCloudFrontUrl("records/7/a.jpg", ImageSize.LIST)).thenReturn("https://cdn/records/7/a.jpg");

        PageResponse<MyExplorationListItemResponse> result =
                myExplorationService.getMyExplorations(1L, ExplorationStatus.COMPLETED, null, RecordExistenceFilter.ALL, 1, 10);

        MyExplorationListItemResponse.RecordSummary summary = result.getData().get(0).getRecord();
        assertThat(summary.recordId()).isEqualTo(7L);
        assertThat(summary.title()).isEqualTo("첫 완주");
        assertThat(summary.thumbnailUrl()).isEqualTo("https://cdn/records/7/a.jpg");
    }

    @Test
    void getMyExploration_성공_시_단건을_반환한다() {
        UserExploration ue = createUserExploration(1L, 1L, 10L, ExplorationStatus.STARTED);
        Exploration e = createExploration(10L, 1L);
        Category c = createCategory(1L, "운동");
        when(userExplorationMapper.findById(1L)).thenReturn(Optional.of(ue));
        when(explorationMapper.findById(10L)).thenReturn(Optional.of(e));
        when(categoryMapper.findById(1L)).thenReturn(c);

        MyExplorationDetailResponse result = myExplorationService.getMyExploration(1L, 1L);

        assertThat(result.getUserExplorationId()).isEqualTo(1L);
        assertThat(result.getCategoryName()).isEqualTo("운동");
    }

    @Test
    void getMyExploration_존재하지_않는_id_시_NOT_FOUND를_던진다() {
        when(userExplorationMapper.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> myExplorationService.getMyExploration(1L, 1L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void getMyExploration_다른_사용자의_탐험_접근_시_FORBIDDEN을_던진다() {
        UserExploration ue = createUserExploration(1L, 2L, 10L, ExplorationStatus.STARTED);
        when(userExplorationMapper.findById(1L)).thenReturn(Optional.of(ue));

        assertThatThrownBy(() -> myExplorationService.getMyExploration(1L, 1L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    void completeExploration_성공_시_complete가_호출된다() {
        UserExploration ue = createUserExploration(1L, 1L, 10L, ExplorationStatus.STARTED);
        when(userExplorationMapper.findById(1L)).thenReturn(Optional.of(ue));
        when(userExplorationMapper.complete(1L)).thenReturn(1);

        CompleteExplorationResponse result = myExplorationService.completeExploration(1L, 1L);

        verify(userExplorationMapper).complete(1L);
        assertThat(result.getUserExplorationId()).isEqualTo(1L);
    }

    @Test
    void completeExploration_존재하지_않는_id_시_NOT_FOUND를_던진다() {
        when(userExplorationMapper.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> myExplorationService.completeExploration(1L, 1L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void completeExploration_다른_사용자의_탐험_시_FORBIDDEN을_던진다() {
        UserExploration ue = createUserExploration(1L, 2L, 10L, ExplorationStatus.STARTED);
        when(userExplorationMapper.findById(1L)).thenReturn(Optional.of(ue));

        assertThatThrownBy(() -> myExplorationService.completeExploration(1L, 1L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    void completeExploration_이미_완료된_탐험_시_INVALID_STATE를_던진다() {
        UserExploration ue = createUserExploration(1L, 1L, 10L, ExplorationStatus.COMPLETED);
        when(userExplorationMapper.findById(1L)).thenReturn(Optional.of(ue));
        when(userExplorationMapper.complete(1L)).thenReturn(0);

        assertThatThrownBy(() -> myExplorationService.completeExploration(1L, 1L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_STATE);
    }
}
