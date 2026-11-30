package com.gak.requirementboard.service;

import com.gak.attachment.constant.AttachmentConstants;
import com.gak.attachment.policy.AttachmentBusinessAccessPolicy;
import com.gak.requirementboard.mapper.RequirementMapper;
import com.gak.user.mapper.user.UserMapper;
import org.springframework.stereotype.Component;

/**
 * 截图沿用共享看板的可见范围，变更统一经过反馈接口的版本校验。
 */
@Component
public class RequirementScreenshotAccessPolicy implements AttachmentBusinessAccessPolicy {

    private final RequirementMapper requirementMapper;
    private final UserMapper userMapper;

    public RequirementScreenshotAccessPolicy(RequirementMapper requirementMapper, UserMapper userMapper) {
        this.requirementMapper = requirementMapper;
        this.userMapper = userMapper;
    }

    @Override
    public String businessType() {
        return AttachmentConstants.BUSINESS_REQUIREMENT_ITEM;
    }

    @Override
    public boolean canView(Long currentUserId, Long businessId) {
        return currentUserId != null && businessId != null
                && userMapper.selectById(currentUserId) != null
                && requirementMapper.selectById(businessId) != null;
    }

    @Override
    public boolean canManage(Long currentUserId, Long businessId) {
        return false;
    }
}
