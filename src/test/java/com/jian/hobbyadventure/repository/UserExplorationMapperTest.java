package com.jian.hobbyadventure.repository;

import com.jian.hobbyadventure.repository.mapper.UserExplorationMapper;
import com.jian.hobbyadventure.repository.condition.UserExplorationCondition;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@MybatisTest
@Sql(statements = {
        "INSERT INTO users (user_id, email, password, nickname) VALUES (1, 'a@a.com', 'pw', 'tester')",
        "INSERT INTO categories (category_id, code, name, display_order) VALUES (1, 'EXE', '운동', 1)",
        "INSERT INTO explorations (id, category_id, title, short_description, description) VALUES (10, 1, '러닝', '요약', '설명')",
        "INSERT INTO user_explorations (id, user_id, exploration_id, status) VALUES (100, 1, 10, 'STARTED')",
        "INSERT INTO user_explorations (id, user_id, exploration_id, status, completed_at) VALUES (101, 1, 10, 'COMPLETED', NOW())"
})
class UserExplorationMapperTest {

    @Autowired
    private UserExplorationMapper userExplorationMapper;

    @Test
    void 목록_조건이_null이면_거르지_않는다() {
        UserExplorationCondition started = UserExplorationCondition.started(1L, null);
        UserExplorationCondition completed = UserExplorationCondition.completed(1L, null, null);

        assertThat(userExplorationMapper.count(started)).isEqualTo(1);
        assertThat(userExplorationMapper.findAll(started)).hasSize(1);
        assertThat(userExplorationMapper.count(completed)).isEqualTo(1);
        assertThat(userExplorationMapper.findPage(completed, 20, 0)).hasSize(1);
    }

    @Test
    void 목록_조건이_빈_목록이면_에러없이_0건이다() {
        UserExplorationCondition emptyCategory = UserExplorationCondition.started(1L, List.of());
        UserExplorationCondition emptyRecordFilter = UserExplorationCondition.completed(1L, null, List.of());

        assertThat(userExplorationMapper.count(emptyCategory)).isZero();
        assertThat(userExplorationMapper.findAll(emptyCategory)).isEmpty();
        assertThat(userExplorationMapper.count(emptyRecordFilter)).isZero();
        assertThat(userExplorationMapper.findPage(emptyRecordFilter, 20, 0)).isEmpty();
    }

    @Test
    void 목록_조건에_값이_있으면_그_id만_가져온다() {
        assertThat(userExplorationMapper.findAll(UserExplorationCondition.started(1L, List.of(10L)))).hasSize(1);
        assertThat(userExplorationMapper.findAll(UserExplorationCondition.started(1L, List.of(99L)))).isEmpty();
        assertThat(userExplorationMapper.findPage(UserExplorationCondition.completed(1L, null, List.of(101L)), 20, 0)).hasSize(1);
        assertThat(userExplorationMapper.findPage(UserExplorationCondition.completed(1L, null, List.of(999L)), 20, 0)).isEmpty();
    }

    @Test
    void 완료처리는_진행중일_때만_바뀌고_두번째는_0행이다() {
        assertThat(userExplorationMapper.complete(100L)).isEqualTo(1);
        assertThat(userExplorationMapper.complete(100L)).isZero();
        assertThat(userExplorationMapper.complete(101L)).isZero();
    }
}
