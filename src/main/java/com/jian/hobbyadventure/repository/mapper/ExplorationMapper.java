package com.jian.hobbyadventure.repository.mapper;

import com.jian.hobbyadventure.domain.Exploration;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Optional;

@Mapper
public interface ExplorationMapper {

    @Update("UPDATE explorations SET view_count = view_count + #{delta} WHERE id = #{explorationId}")
    void incrementViewCount(@Param("explorationId") Long explorationId, @Param("delta") Long delta);

    List<Exploration> findPage(@Param("categoryId") Long categoryId, @Param("size") int size, @Param("offset") int offset);

    long count(@Param("categoryId") Long categoryId);

    @Select("SELECT * FROM explorations WHERE id = #{id}")
    Optional<Exploration> findById(Long id);

    @Select("SELECT EXISTS(SELECT 1 FROM explorations WHERE id = #{id})")
    boolean existsById(Long id);

    @Select("SELECT id FROM explorations WHERE category_id = #{categoryId}")
    List<Long> findIdsByCategoryId(@Param("categoryId") Long categoryId);

    @Select("<script>SELECT * FROM explorations WHERE id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>" +
            "</script>")
    List<Exploration> findAllByIds(@Param("ids") List<Long> ids);
}
