package com.jian.hobbyadventure.dto.request;

import com.jian.hobbyadventure.domain.Emotion;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class UpdateRecordRequest {

    @Pattern(regexp = "(?s).*\\S.*", message = "제목을 입력해주세요.")
    @Size(max = 255, message = "제목은 255자 이하여야 합니다.")
    private String title;
    @PastOrPresent(message = "방문 날짜는 오늘까지만 선택할 수 있습니다.")
    private LocalDate visitedDate;

    @Min(value = 1, message = "별점은 1 이상이어야 합니다.")
    @Max(value = 5, message = "별점은 5 이하여야 합니다.")
    private Integer rating;

    private Emotion emotionCode;
    @Size(max = 255, message = "장소는 255자 이하여야 합니다.")
    private String placeName;
    @Pattern(regexp = "(?s).*\\S.*", message = "내용을 입력해주세요.")
    private String content;

    // 삭제할 기존 사진 id 목록 (선택 사항, 없으면 삭제 없음)
    private List<Long> deleteImageIds;
}
