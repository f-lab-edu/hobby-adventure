package com.jian.hobbyadventure.repository;

import com.jian.hobbyadventure.repository.mapper.UserExplorationMapper;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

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
    void 완료처리는_진행중일_때만_바뀌고_두번째는_0행이다() {
        assertThat(userExplorationMapper.complete(100L)).isEqualTo(1);
        assertThat(userExplorationMapper.complete(100L)).isZero();
        assertThat(userExplorationMapper.complete(101L)).isZero();
    }
}
