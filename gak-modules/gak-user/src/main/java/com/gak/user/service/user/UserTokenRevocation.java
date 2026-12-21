package com.gak.user.service.user;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** 密码更新提交后再吊销当前用户的所有令牌。 */
record UserTokenRevocation(TokenService tokens, Long userId) implements TransactionSynchronization {
    static void schedule(TokenService tokens, Long userId) {
        var revocation = new UserTokenRevocation(tokens, userId);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(revocation);
        } else {
            revocation.afterCommit();
        }
    }

    @Override
    public void afterCommit() {
        tokens.revokeByUserId(userId);
    }
}
