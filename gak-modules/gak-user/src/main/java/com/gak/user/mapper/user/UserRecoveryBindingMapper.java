package com.gak.user.mapper.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gak.user.domain.user.UserRecoveryBinding;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/** 找回绑定的写入由用户行锁和已验证目标的唯一索引共同保护。 */
@Mapper
public interface UserRecoveryBindingMapper extends BaseMapper<UserRecoveryBinding> {
    @Insert("""
            INSERT INTO gak_user_recovery_binding
                (id, user_id, channel_type, target_identifier, verified, verified_at, created_at, updated_at)
            VALUES (#{id}, #{userId}, #{channelType}, #{target}, true, #{now}, #{now}, #{now})
            ON CONFLICT (user_id, channel_type) DO UPDATE
                SET target_identifier = EXCLUDED.target_identifier, verified = true,
                    verified_at = EXCLUDED.verified_at, updated_at = EXCLUDED.updated_at
            """)
    void upsertVerified(@Param("id") Long id, @Param("userId") Long userId,
                        @Param("channelType") String channelType, @Param("target") String target,
                        @Param("now") LocalDateTime now);

    @Update("""
            UPDATE gak_user_recovery_binding
            SET verified = false, verified_at = NULL, updated_at = #{now}
            WHERE user_id = #{userId} AND channel_type = 'EMAIL' AND verified = true
            """)
    void invalidateEmail(@Param("userId") Long userId, @Param("now") LocalDateTime now);
}
