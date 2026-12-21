package com.gak.user.service.user;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.gak.framework.dictionary.DataDictionaryUsageSupport;
import com.gak.framework.exception.BusinessException;
import com.gak.framework.response.PagedResult;
import com.gak.user.constant.UserSecurityConstants;
import com.gak.user.domain.user.User;
import com.gak.user.dto.user.CreateUserRequest;
import com.gak.user.dto.user.ResetPasswordRequest;
import com.gak.user.dto.user.UpdateUserRequest;
import com.gak.user.dto.user.UpdateUserStatusRequest;
import com.gak.user.dto.user.UpdateMyProfileRequest;
import com.gak.user.dto.user.UserQueryRequest;
import com.gak.user.enums.RecoveryChannelType;
import com.gak.user.mapper.user.UserRecoveryBindingMapper;
import com.gak.user.mapper.user.UserMapper;
import com.gak.user.service.user.UserValidationSupport.StatusEnabledPair;
import com.gak.user.vo.user.UserListItemVO;
import com.gak.user.vo.user.UserProfileVO;
import java.util.Collections;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

/**
 * 后台用户管理服务。
 */
@Service
public class SystemUserService {

    private static final String APP_CODE = "APP_USER_MANAGEMENT";
    private static final String MODULE_CODE = "SYSTEM_USER";
    private static final String DEFAULT_ADMIN_USERNAME = "admin";

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final DataDictionaryUsageSupport dataDictionaryUsageSupport;
    private final TokenService tokenService;
    private final UserRecoveryBindingMapper recoveryBindings;
    private final PasswordRecoveryChallengeService recoveryChallenges;

    public SystemUserService(UserMapper userMapper,
                             PasswordEncoder passwordEncoder,
                             DataDictionaryUsageSupport dataDictionaryUsageSupport,
                             TokenService tokenService,
                             UserRecoveryBindingMapper recoveryBindings,
                             PasswordRecoveryChallengeService recoveryChallenges) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.dataDictionaryUsageSupport = dataDictionaryUsageSupport;
        this.tokenService = tokenService;
        this.recoveryBindings = recoveryBindings;
        this.recoveryChallenges = recoveryChallenges;
    }

    public PagedResult<UserListItemVO> page(Long currentUserId, UserQueryRequest request) {
        requireAdminOperator(currentUserId);
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        String keyword = UserValidationSupport.trimToNull(request.getKeyword());
        if (StringUtils.hasText(keyword)) {
            wrapper.and(query -> query.like("username", keyword)
                    .or()
                    .like("display_name", keyword)
                    .or()
                    .like("phone", keyword)
                    .or()
                    .like("email", keyword));
        }
        if (StringUtils.hasText(request.getStatus())) {
            String status = normalizeStatusValue(request.getStatus(), true, UserSecurityConstants.ENABLED_STATUS);
            wrapper.eq("status", status);
        }
        if (StringUtils.hasText(request.getRoleCode())) {
            wrapper.eq("role_code", normalizeRoleCode(request.getRoleCode(), false));
        }
        wrapper.orderByDesc("created_at").orderByDesc("id");

        List<User> users = userMapper.selectList(wrapper);
        List<UserListItemVO> list = new ArrayList<>();
        long total = users.size();
        long fromIndex = Math.max((request.getPageNo() - 1) * request.getPageSize(), 0L);
        long toIndex = Math.min(fromIndex + request.getPageSize(), total);
        if (fromIndex >= total) {
            return new PagedResult<>(Collections.emptyList(), total);
        }
        for (User user : users.subList((int) fromIndex, (int) toIndex)) {
            list.add(toUserListItem(user));
        }
        return new PagedResult<>(list, total);
    }

    @Transactional
    public UserProfileVO create(Long currentUserId, CreateUserRequest request) {
        requireAdminOperator(currentUserId);
        String username = normalizeUsername(request.getUsername());
        ensureUsernameUnique(username, null);
        String roleCode = normalizeRoleCode(request.getRoleCode(), true);
        String status = normalizeStatusValue(request.getStatus(), true, UserSecurityConstants.ENABLED_STATUS);
        StatusEnabledPair statusEnabledPair = UserValidationSupport.normalizeStatusEnabled(
                status,
                request.getEnabled(),
                isEnabledStatus(status)
        );
        String password = request.getInitialPassword().trim();
        UserValidationSupport.validatePasswordLength(password);

        LocalDateTime now = LocalDateTime.now();
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setDisplayName(resolveDisplayName(request.getDisplayName(), username));
        user.setPhone(UserValidationSupport.trimToNull(request.getPhone()));
        user.setEmail(UserValidationSupport.trimToNull(request.getEmail()));
        user.setRoleCode(roleCode);
        user.setStatus(statusEnabledPair.status());
        user.setEnabled(statusEnabledPair.enabled());
        user.setForceChangePassword(false);
        user.setRemark(UserValidationSupport.trimToNull(request.getRemark()));
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        userMapper.insert(user);
        return toUserProfile(user);
    }

    @Transactional
    public UserProfileVO update(Long currentUserId, Long id, UpdateUserRequest request) {
        requireAdminOperator(currentUserId);
        userMapper.lockUser(id);
        User current = getByIdOrThrow(id);
        String previousRoleCode = resolveCurrentRoleCode(current);
        String username = normalizeUsername(request.getUsername());
        ensureUsernameUnique(username, id);
        String roleCode = normalizeRoleCode(request.getRoleCode(), true, previousRoleCode);
        String status = normalizeStatusValue(request.getStatus(), true, resolveCurrentStatus(current));
        StatusEnabledPair statusEnabledPair = UserValidationSupport.normalizeStatusEnabled(
                status,
                request.getEnabled(),
                isEnabledStatus(status)
        );
        validateProtectedAccountMutation(current, currentUserId, roleCode, statusEnabledPair);

        current.setUsername(username);
        current.setDisplayName(resolveDisplayName(request.getDisplayName(), username));
        current.setPhone(UserValidationSupport.trimToNull(request.getPhone()));
        updateProfileEmail(current, request.getEmail());
        current.setRoleCode(roleCode);
        current.setStatus(statusEnabledPair.status());
        current.setEnabled(statusEnabledPair.enabled());
        current.setRemark(UserValidationSupport.trimToNull(request.getRemark()));
        current.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(current);
        if (!statusEnabledPair.enabled() || !previousRoleCode.equalsIgnoreCase(roleCode)) {
            tokenService.revokeByUserId(id);
        }
        return toUserProfile(current);
    }

    @Transactional
    public void delete(Long id, Long currentUserId) {
        requireAdminOperator(currentUserId);
        User current = getByIdOrThrow(id);
        if (DEFAULT_ADMIN_USERNAME.equalsIgnoreCase(current.getUsername())) {
            throw new BusinessException("ADMIN_DELETE_FORBIDDEN", "默认管理员账号不可删除");
        }
        if (current.getId().equals(currentUserId)) {
            throw new BusinessException("SELF_DELETE_FORBIDDEN", "当前登录用户不能删除自己");
        }
        userMapper.deleteById(id);
        tokenService.revokeByUserId(id);
    }

    @Transactional
    public void updateStatus(Long currentUserId, Long id, UpdateUserStatusRequest request) {
        requireAdminOperator(currentUserId);
        User current = getByIdOrThrow(id);
        String status = normalizeStatusValue(request.getStatus(), true, resolveCurrentStatus(current));
        StatusEnabledPair statusEnabledPair = UserValidationSupport.normalizeStatusEnabled(
                status,
                request.getEnabled(),
                isEnabledStatus(status)
        );
        validateProtectedAccountStatusChange(current, currentUserId, statusEnabledPair);

        User updatedUser = new User();
        updatedUser.setId(id);
        updatedUser.setStatus(statusEnabledPair.status());
        updatedUser.setEnabled(statusEnabledPair.enabled());
        updatedUser.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(updatedUser);
        if (!statusEnabledPair.enabled()) {
            tokenService.revokeByUserId(id);
        }
    }

    @Transactional
    public void resetPassword(Long currentUserId, Long id, ResetPasswordRequest request) {
        requireAdminOperator(currentUserId);
        userMapper.lockUser(id);
        getByIdOrThrow(id);
        User updatedUser = new User();
        updatedUser.setId(id);
        updatedUser.setPasswordHash(passwordEncoder.encode(request.getNewPassword().trim()));
        updatedUser.setForceChangePassword(Boolean.TRUE.equals(request.getForceChange()));
        updatedUser.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(updatedUser);
        recoveryChallenges.invalidatePending(id, null, null, updatedUser.getUpdatedAt());
        UserTokenRevocation.schedule(tokenService, id);
    }

    // 个人中心自助读写：任何已登录且启用的用户都可访问，不要求管理员，也不能改动角色、状态与用户名。
    public UserProfileVO getMyProfile(Long currentUserId) {
        return toUserProfile(requireEnabledAccount(currentUserId));
    }

    @Transactional
    public UserProfileVO updateMyProfile(Long currentUserId, UpdateMyProfileRequest request) {
        if (currentUserId != null) {
            userMapper.lockUser(currentUserId);
        }
        User current = requireEnabledAccount(currentUserId);
        current.setDisplayName(resolveDisplayName(request.getDisplayName(), current.getUsername()));
        current.setPhone(UserValidationSupport.trimToNull(request.getPhone()));
        updateProfileEmail(current, request.getEmail());
        current.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(current);
        return toUserProfile(current);
    }

    private void updateProfileEmail(User user, String requestedEmail) {
        String previousEmail = user.getEmail();
        String nextEmail = UserValidationSupport.trimToNull(requestedEmail);
        LocalDateTime now = LocalDateTime.now();
        if (!Objects.equals(UserValidationSupport.normalizeEmail(previousEmail),
                UserValidationSupport.normalizeEmail(nextEmail))) {
            recoveryBindings.invalidateEmail(user.getId(), now);
            recoveryChallenges.invalidatePending(user.getId(), null, RecoveryChannelType.EMAIL, now);
        }
        if (nextEmail == null && previousEmail != null) {
            // updateById 跳过 null，清空资料邮箱时需要显式写入。
            userMapper.updateEmail(user.getId(), null, now);
        }
        user.setEmail(nextEmail);
    }

    private User requireEnabledAccount(Long currentUserId) {
        if (currentUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录或登录已过期");
        }
        User current = userMapper.selectById(currentUserId);
        if (current == null || !isAccountEnabled(current)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户已失效，请重新登录");
        }
        return current;
    }

    private User requireAdminOperator(Long currentUserId) {
        User operator = requireEnabledAccount(currentUserId);
        if (!UserSecurityConstants.ADMIN_ROLE_CODE.equalsIgnoreCase(resolveCurrentRoleCode(operator))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅管理员可执行用户管理操作");
        }
        return operator;
    }

    private void validateProtectedAccountMutation(User target,
                                                  Long currentUserId,
                                                  String targetRoleCode,
                                                  StatusEnabledPair statusEnabledPair) {
        if (!UserSecurityConstants.ADMIN_ROLE_CODE.equalsIgnoreCase(targetRoleCode)) {
            if (DEFAULT_ADMIN_USERNAME.equalsIgnoreCase(target.getUsername())) {
                throw new BusinessException("ADMIN_ROLE_CHANGE_FORBIDDEN", "默认管理员账号不可降级");
            }
            if (target.getId().equals(currentUserId)) {
                throw new BusinessException("SELF_ROLE_CHANGE_FORBIDDEN", "当前登录管理员不能降级自己");
            }
        }
        validateProtectedAccountStatusChange(target, currentUserId, statusEnabledPair);
    }

    private void validateProtectedAccountStatusChange(User target,
                                                      Long currentUserId,
                                                      StatusEnabledPair statusEnabledPair) {
        boolean disabling = !statusEnabledPair.enabled() || !isEnabledStatus(statusEnabledPair.status());
        if (!disabling) {
            return;
        }
        if (DEFAULT_ADMIN_USERNAME.equalsIgnoreCase(target.getUsername())) {
            throw new BusinessException("ADMIN_DISABLE_FORBIDDEN", "默认管理员账号不可禁用");
        }
        if (target.getId().equals(currentUserId)) {
            throw new BusinessException("SELF_DISABLE_FORBIDDEN", "当前登录用户不能禁用自己");
        }
    }

    private boolean isAccountEnabled(User user) {
        String status = resolveCurrentStatus(user);
        boolean enabled = user.getEnabled() != null ? user.getEnabled() : isEnabledStatus(status);
        return isEnabledStatus(status) && enabled;
    }

    private User getByIdOrThrow(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    private void ensureUsernameUnique(String username, Long excludeId) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username);
        if (excludeId != null) {
            wrapper.ne("id", excludeId);
        }
        Long count = userMapper.selectCount(wrapper);
        if (count != null && count > 0L) {
            throw new BusinessException("USERNAME_EXISTS", "用户名已存在");
        }
    }

    private String normalizeUsername(String username) {
        return UserValidationSupport.trimToNull(username);
    }

    private String resolveDisplayName(String displayName, String username) {
        String trimmed = UserValidationSupport.trimToNull(displayName);
        return StringUtils.hasText(trimmed) ? trimmed : username;
    }

    private String resolveCurrentStatus(User user) {
        return StringUtils.hasText(user.getStatus()) ? user.getStatus() : UserSecurityConstants.ENABLED_STATUS;
    }

    private String resolveCurrentRoleCode(User user) {
        return StringUtils.hasText(user.getRoleCode()) ? user.getRoleCode() : UserSecurityConstants.DEFAULT_ROLE_CODE;
    }

    private UserProfileVO toUserProfile(User user) {
        UserProfileVO vo = new UserProfileVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setDisplayName(user.getDisplayName());
        vo.setPhone(user.getPhone());
        vo.setEmail(user.getEmail());
        vo.setRoleCode(resolveCurrentRoleCode(user));
        String status = resolveCurrentStatus(user);
        vo.setStatus(status);
        vo.setEnabled(user.getEnabled() != null ? user.getEnabled() : isEnabledStatus(status));
        vo.setForceChangePassword(Boolean.TRUE.equals(user.getForceChangePassword()));
        vo.setLastLoginTime(user.getLastLoginTime());
        return vo;
    }

    private UserListItemVO toUserListItem(User user) {
        UserListItemVO vo = new UserListItemVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setDisplayName(user.getDisplayName());
        vo.setPhone(user.getPhone());
        vo.setEmail(user.getEmail());
        vo.setRoleCode(resolveCurrentRoleCode(user));
        String status = resolveCurrentStatus(user);
        vo.setStatus(status);
        vo.setEnabled(user.getEnabled() != null ? user.getEnabled() : isEnabledStatus(status));
        vo.setLastLoginTime(user.getLastLoginTime());
        vo.setCreatedAt(user.getCreatedAt());
        vo.setRemark(user.getRemark());
        return vo;
    }

    private String normalizeRoleCode(String roleCode, boolean allowNull) {
        return normalizeRoleCode(roleCode, allowNull, UserSecurityConstants.DEFAULT_ROLE_CODE);
    }

    private String normalizeRoleCode(String roleCode, boolean allowNull, String defaultRoleCode) {
        String normalized = normalizeUserMetadataValue("roleCode", roleCode, !allowNull, "ROLE_CODE_INVALID", "roleCode 非法");
        if (normalized == null) {
            return defaultRoleCode;
        }
        return normalized;
    }

    private String normalizeStatusValue(String status, boolean allowNull, String defaultStatus) {
        String normalized = normalizeUserMetadataValue("status", status, !allowNull, "USER_STATUS_INVALID", "status 非法");
        if (normalized == null) {
            return defaultStatus;
        }
        return normalized;
    }

    private boolean isEnabledStatus(String status) {
        return UserSecurityConstants.ENABLED_STATUS.equalsIgnoreCase(status);
    }

    private String normalizeUserMetadataValue(String bizFieldCode,
                                              String value,
                                              boolean required,
                                              String errorCode,
                                              String message) {
        try {
            return dataDictionaryUsageSupport.normalizeValueByUsage(APP_CODE, MODULE_CODE, bizFieldCode, value, required);
        } catch (BusinessException exception) {
            throw new BusinessException(errorCode, message);
        }
    }
}
