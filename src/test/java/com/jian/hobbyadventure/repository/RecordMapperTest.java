package com.jian.hobbyadventure.repository;

import com.jian.hobbyadventure.domain.Emotion;
import com.jian.hobbyadventure.domain.Record;
import com.jian.hobbyadventure.repository.mapper.RecordMapper;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@MybatisTest
@Sql(statements = {
        "INSERT INTO users (user_id, email, password, nickname) VALUES (1, 'a@a.com', 'pw', 'tester')",
        "INSERT INTO categories (category_id, code, name, display_order) VALUES (1, 'EXE', '운동', 1)",
        "INSERT INTO explorations (id, category_id, title, short_description, description) VALUES (10, 1, '러닝', '요약', '설명')",
        "INSERT INTO user_explorations (id, user_id, exploration_id, status, completed_at) VALUES (100, 1, 10, 'COMPLETED', NOW())",
        "INSERT INTO user_explorations (id, user_id, exploration_id, status, completed_at) VALUES (101, 1, 10, 'COMPLETED', NOW())",
        "INSERT INTO user_explorations (id, user_id, exploration_id, status, completed_at) VALUES (102, 1, 10, 'COMPLETED', NOW())"
})
class RecordMapperTest {

    @Autowired
    private RecordMapper recordMapper;

    @Test
    void 한_탐험에_기록을_두_번_넣으면_DB가_막는다() {
        recordMapper.insert(createRecord(100L));

        assertThatThrownBy(() -> recordMapper.insert(createRecord(100L)))
                .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void 고른_탐험의_기록만_세고_한_페이지씩_가져온다() {
        recordMapper.insert(createRecord(100L));
        recordMapper.insert(createRecord(101L));

        assertThat(recordMapper.count(List.of(100L), null, null)).isEqualTo(1);
        assertThat(recordMapper.count(List.of(100L, 101L), null, null)).isEqualTo(2);
        assertThat(recordMapper.findPage(List.of(100L, 101L), null, null, 1, 0)).hasSize(1);
        assertThat(recordMapper.findPage(List.of(100L, 101L), null, null, 1, 2)).isEmpty();
    }

    @Test
    void 방문_날짜가_최근인_순으로_가져오고_같은_날이면_나중에_쓴_기록이_먼저다() {
        recordMapper.insert(createRecord(100L, LocalDate.of(2026, 12, 5)));
        recordMapper.insert(createRecord(101L, LocalDate.of(2026, 12, 1)));
        recordMapper.insert(createRecord(102L, LocalDate.of(2026, 12, 5)));

        assertThat(recordMapper.findPage(List.of(100L, 101L, 102L), null, null, 10, 0))
                .extracting(Record::getUserExplorationId)
                .containsExactly(102L, 100L, 101L);
    }

    @Test
    void 연도와_월을_고르면_그때_방문한_기록만_세고_가져온다() {
        recordMapper.insert(createRecord(100L, LocalDate.of(2028, 2, 29)));
        recordMapper.insert(createRecord(101L, LocalDate.of(2028, 3, 1)));
        recordMapper.insert(createRecord(102L, LocalDate.of(2027, 2, 28)));
        List<Long> userExplorationIds = List.of(100L, 101L, 102L);

        assertThat(recordMapper.count(userExplorationIds, 2028, 2)).isEqualTo(1);
        assertThat(recordMapper.findPage(userExplorationIds, 2028, 2, 10, 0))
                .extracting(Record::getUserExplorationId).containsExactly(100L);
        assertThat(recordMapper.count(userExplorationIds, 2028, null)).isEqualTo(2);
        assertThat(recordMapper.findPage(userExplorationIds, 2028, null, 10, 0))
                .extracting(Record::getUserExplorationId).containsExactly(101L, 100L);
    }

    private Record createRecord(Long userExplorationId) {
        return createRecord(userExplorationId, LocalDate.of(2026, 12, 1));
    }

    private Record createRecord(Long userExplorationId, LocalDate visitedDate) {
        return Record.create(userExplorationId, "제목", visitedDate, 4, Emotion.HAPPY, null, "내용");
    }
}
