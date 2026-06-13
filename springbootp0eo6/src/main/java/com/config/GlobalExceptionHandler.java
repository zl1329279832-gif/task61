package com.config;

import com.entity.EIException;
import com.utils.R;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理
 * 将 EIException 业务异常转为 R 错误响应，
 * 同时兜底死锁异常给出友好提示
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 业务异常（出价校验失败、关拍校验失败等）
     */
    @ExceptionHandler(EIException.class)
    public R handleEIException(EIException e) {
        log.warn("业务异常: {}", e.getMsg());
        return R.error(e.getCode(), e.getMsg());
    }

    /**
     * 死锁异常兜底：两人同时出价极端情况下的安全网
     */
    @ExceptionHandler(DeadlockLoserDataAccessException.class)
    public R handleDeadlock(DeadlockLoserDataAccessException e) {
        log.warn("死锁冲突，请重试: {}", e.getMessage());
        return R.error("出价冲突，请重试");
    }

    /**
     * 未预期异常兜底
     */
    @ExceptionHandler(Exception.class)
    public R handleException(Exception e) {
        log.error("系统异常", e);
        return R.error("系统异常，请稍后重试");
    }
}
