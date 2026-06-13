package com.service;

/**
 * 竞拍业务服务
 * 封装出价、关拍、定时关拍等核心竞价逻辑
 */
public interface JingpaiService {

    /**
     * 出价
     * @param shangpinId 拍卖商品 id
     * @param bidAmount  出价金额
     * @param yonghuId   出价用户 id
     * @return 出价结果描述
     */
    String placeBid(Long shangpinId, Integer bidAmount, Long yonghuId);

    /**
     * 关闭单个拍卖（管理员手动或定时调用）
     * 若有出价则自动生成赢家订单，否则标记为流拍
     * @param shangpinId 拍卖商品 id
     * @return 关拍结果描述
     */
    String closeAuction(Long shangpinId);

    /**
     * 批量关闭所有已过结盘时间但仍在进行中的拍卖
     * 由定时任务驱动，也可管理员手动触发
     * @return 处理结果描述
     */
    String closeExpiredAuctions();
}
