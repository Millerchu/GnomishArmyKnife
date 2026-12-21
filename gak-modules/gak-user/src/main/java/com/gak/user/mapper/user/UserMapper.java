package com.gak.user.mapper.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gak.user.domain.user.User;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 用户 Mapper。
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
    @Select("SELECT id FROM gak_user WHERE id = #{id} FOR UPDATE")
    Long lockUser(@Param("id") Long id);

    @Update("UPDATE gak_user SET email = #{email,jdbcType=VARCHAR}, updated_at = #{now} WHERE id = #{id}")
    void updateEmail(@Param("id") Long id, @Param("email") String email, @Param("now") LocalDateTime now);
}
