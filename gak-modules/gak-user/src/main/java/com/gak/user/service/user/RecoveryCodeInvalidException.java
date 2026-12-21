package com.gak.user.service.user;

import com.gak.framework.exception.BusinessException;

/** 核验失败时只提交失败计数，其他业务异常照常回滚。 */
final class RecoveryCodeInvalidException extends BusinessException {
    RecoveryCodeInvalidException() {
        super("RECOVERY_CODE_INVALID", "动态验证码错误或已过期");
    }
}
