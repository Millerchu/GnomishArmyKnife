package com.gak.user.domain.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.gak.user.enums.PasswordChallengeScene;
import com.gak.user.enums.PasswordChallengeStatus;
import com.gak.user.enums.RecoveryChannelType;
import java.time.LocalDateTime;

/** 映射 gak_password_reset_challenge。 */
@TableName("gak_password_reset_challenge")
public class PasswordResetChallenge {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private PasswordChallengeScene scene;
    private RecoveryChannelType channelType;
    private String targetIdentifier;
    private String codeHash;
    private Integer verifyFailCount;
    private PasswordChallengeStatus status;
    private String requestIp;
    private String contactNote;
    private LocalDateTime expiresAt;
    private LocalDateTime usedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public PasswordChallengeScene getScene() {
        return scene;
    }

    public void setScene(PasswordChallengeScene scene) {
        this.scene = scene;
    }

    public RecoveryChannelType getChannelType() {
        return channelType;
    }

    public void setChannelType(RecoveryChannelType channelType) {
        this.channelType = channelType;
    }

    public String getTargetIdentifier() {
        return targetIdentifier;
    }

    public void setTargetIdentifier(String targetIdentifier) {
        this.targetIdentifier = targetIdentifier;
    }

    public String getCodeHash() {
        return codeHash;
    }

    public void setCodeHash(String codeHash) {
        this.codeHash = codeHash;
    }

    public Integer getVerifyFailCount() {
        return verifyFailCount;
    }

    public void setVerifyFailCount(Integer verifyFailCount) {
        this.verifyFailCount = verifyFailCount;
    }

    public PasswordChallengeStatus getStatus() {
        return status;
    }

    public void setStatus(PasswordChallengeStatus status) {
        this.status = status;
    }

    public String getRequestIp() {
        return requestIp;
    }

    public void setRequestIp(String requestIp) {
        this.requestIp = requestIp;
    }

    public String getContactNote() {
        return contactNote;
    }

    public void setContactNote(String contactNote) {
        this.contactNote = contactNote;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public LocalDateTime getUsedAt() {
        return usedAt;
    }

    public void setUsedAt(LocalDateTime usedAt) {
        this.usedAt = usedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
