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

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@MybatisTest
@Sql(statements = {
        "INSERT INTO users (user_id, email, password, nickname) VALUES (1, 'a@a.com', 'pw', 'tester')",
        "INSERT INTO categories (category_id, code, name, display_order) VALUES (1, 'EXE', '운동', 1)",
        "INSERT INTO explorations (id, category_id, title, short_description, description) VALUES (10, 1, '러닝', '요약', '설명')",
        "INSERT INTO user_explorations (id, user_id, exploration_id, status, completed_at) VALUES (100, 1, 10, 'COMPLETED', NOW())"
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

    private Record createRecord(Long userExplorationId) {
        return Record.create(userExplorationId, "제목", LocalDate.of(2026, 12, 1), 4, Emotion.HAPPY, null, "내용");
    }
}
