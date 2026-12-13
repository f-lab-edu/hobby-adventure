package com.jian.hobbyadventure.repository;

import com.jian.hobbyadventure.domain.RecordImage;
import com.jian.hobbyadventure.repository.mapper.RecordImageMapper;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@MybatisTest
@Sql(statements = {
        "INSERT INTO users (user_id, email, password, nickname) VALUES (1, 'a@a.com', 'pw', 'tester')",
        "INSERT INTO categories (category_id, code, name, display_order) VALUES (1, 'EXE', '운동', 1)",
        "INSERT INTO explorations (id, category_id, title, short_description, description) VALUES (10, 1, '러닝', '요약', '설명')",
        "INSERT INTO user_explorations (id, user_id, exploration_id, status) VALUES (100, 1, 10, 'COMPLETED')",
        "INSERT INTO user_explorations (id, user_id, exploration_id, status) VALUES (101, 1, 10, 'COMPLETED')",
        "INSERT INTO records (id, user_exploration_id, title, visited_date, rating, emotion_code, content) VALUES (7, 100, 'a', '2026-01-01', 5, 'HAPPY', 'c')",
        "INSERT INTO records (id, user_exploration_id, title, visited_date, rating, emotion_code, content) VALUES (8, 101, 'b', '2026-01-01', 5, 'HAPPY', 'c')",
        "INSERT INTO record_images (record_id, image_url, image_order) VALUES (7, 'records/7/c.jpg', 3)",
        "INSERT INTO record_images (record_id, image_url, image_order) VALUES (7, 'records/7/a.jpg', 1)",
        "INSERT INTO record_images (record_id, image_url, image_order) VALUES (7, 'records/7/b.jpg', 2)",
        "INSERT INTO record_images (record_id, image_url, image_order) VALUES (8, 'records/8/e.jpg', 5)",
        "INSERT INTO record_images (record_id, image_url, image_order) VALUES (8, 'records/8/d.jpg', 2)"
})
class RecordImageMapperTest {

    @Autowired
    private RecordImageMapper recordImageMapper;

    @Test
    void 기록마다_순서가_가장_작은_사진_1장만_가져온다() {
        List<RecordImage> firstImages = recordImageMapper.findFirstPerRecord(List.of(7L, 8L)).stream()
                .sorted(Comparator.comparing(RecordImage::getRecordId))
                .toList();

        assertThat(firstImages).hasSize(2);
        assertThat(firstImages.get(0).getImageUrl()).isEqualTo("records/7/a.jpg");
        assertThat(firstImages.get(1).getImageUrl()).isEqualTo("records/8/d.jpg");
    }

    @Test
    void 고른_사진만_지우고_나머지는_남긴다() {
        List<RecordImage> images = recordImageMapper.findAllByRecordId(7L);

        recordImageMapper.deleteByIds(List.of(images.get(0).getId(), images.get(2).getId()));

        assertThat(recordImageMapper.findAllByRecordId(7L))
                .extracting(RecordImage::getImageUrl)
                .containsExactly("records/7/b.jpg");
        assertThat(recordImageMapper.findAllByRecordId(8L)).hasSize(2);
    }
}
