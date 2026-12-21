package com.gak.user.mapper.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gak.user.domain.user.PasswordResetChallenge;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PasswordResetChallengeMapper extends BaseMapper<PasswordResetChallenge> {
    // 配额共享同一个发信箱，短事务串行检查并预留，全程不持锁做 SMTP I/O。
    @Select("SELECT 1 FROM pg_advisory_xact_lock(47621, 1)")
    int lockMailQuota();

    @Update("""
            UPDATE gak_password_reset_challenge
            SET status = 'EXHAUSTED', code_hash = NULL, updated_at = #{now}
            WHERE user_id = #{userId} AND status = 'PENDING'
              AND (CAST(#{scene} AS varchar) IS NULL OR scene = #{scene})
              AND (CAST(#{channel} AS varchar) IS NULL OR channel_type = #{channel})
            """)
    void invalidatePending(@Param("userId") Long userId, @Param("scene") String scene,
                           @Param("channel") String channel, @Param("now") LocalDateTime now);

    @Delete("DELETE FROM gak_password_reset_challenge WHERE created_at < #{cutoff}")
    void deleteOlderThan(@Param("cutoff") LocalDateTime cutoff);
}
