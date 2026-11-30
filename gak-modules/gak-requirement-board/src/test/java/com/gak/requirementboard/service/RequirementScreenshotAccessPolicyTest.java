package com.gak.requirementboard.service;

import com.gak.requirementboard.domain.Requirement;
import com.gak.requirementboard.mapper.RequirementMapper;
import com.gak.user.domain.user.User;
import com.gak.user.mapper.user.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RequirementScreenshotAccessPolicyTest {

    @Mock
    private RequirementMapper requirementMapper;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private RequirementScreenshotAccessPolicy policy;

    @Test
    void sharesScreenshotsWithExistingUsersWhileFeedbackExists() {
        Requirement feedback = new Requirement();
        feedback.setCreatorUserId(1L);
        when(requirementMapper.selectById(100L)).thenReturn(feedback);
        when(userMapper.selectById(2L)).thenReturn(new User());

        assertTrue(policy.canView(2L, 100L));
        assertFalse(policy.canView(null, 100L));
        assertFalse(policy.canView(3L, 100L));
        assertFalse(policy.canView(2L, 101L));
        assertFalse(policy.canManage(1L, 100L));
    }
}
