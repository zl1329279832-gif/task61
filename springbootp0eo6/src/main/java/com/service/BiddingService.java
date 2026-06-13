package com.service;

import com.utils.R;

/**
 * 竞价业务接口
 */
public interface BiddingService {

    /**
     * 用户出价
     * @param shangpinId 拍卖商品ID
     * @param bidPrice   出价金额
     * @param username   当前登录用户名
     * @return 操作结果
     */
    R placeBid(Long shangpinId, Integer bidPrice, String username);

    /**
     * 手动关拍（管理员调用）
     * @param shangpinId 拍卖商品ID
     * @return 操作结果
     */
    R closeAuction(Long shangpinId);

    /**
     * 定时扫描并关闭已过期的拍卖
     */
    void autoCloseExpiredAuctions();
}
