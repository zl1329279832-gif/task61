package com.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.service.BiddingService;

/**
 * 拍卖定时任务：自动关闭过期的拍卖活动
 */
@Component
public class AuctionScheduledTask {

    private static final Logger logger = LoggerFactory.getLogger(AuctionScheduledTask.class);

    @Autowired
    private BiddingService biddingService;

    /**
     * 每分钟扫描一次，关闭已过期的拍卖
     */
    @Scheduled(fixedRate = 60000)
    public void checkAndCloseExpiredAuctions() {
        try {
            biddingService.autoCloseExpiredAuctions();
        } catch (Exception e) {
            logger.error("定时关拍任务异常: {}", e.getMessage(), e);
        }
    }
}
