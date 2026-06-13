package com.controller;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.service.BiddingService;
import com.utils.R;

import java.util.Map;

/**
 * 竞价接口
 */
@RestController
@RequestMapping("/bidding")
public class BiddingController {

    @Autowired
    private BiddingService biddingService;

    /**
     * 用户出价
     * 请求体: { "shangpinId": 商品ID, "bidPrice": 出价金额 }
     */
    @RequestMapping("/bid")
    public R bid(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        // 从session获取当前登录用户
        Object tableNameObj = request.getSession().getAttribute("tableName");
        if (tableNameObj == null || !"yonghu".equals(tableNameObj.toString())) {
            return R.error("请先以用户身份登录");
        }
        String username = (String) request.getSession().getAttribute("username");
        if (username == null || username.isEmpty()) {
            return R.error("请先登录");
        }

        // 解析参数
        Object shangpinIdObj = params.get("shangpinId");
        Object bidPriceObj = params.get("bidPrice");
        if (shangpinIdObj == null || bidPriceObj == null) {
            return R.error("缺少商品ID或出价金额");
        }

        Long shangpinId;
        Integer bidPrice;
        try {
            shangpinId = Long.valueOf(shangpinIdObj.toString());
            bidPrice = Integer.valueOf(bidPriceObj.toString());
        } catch (NumberFormatException e) {
            return R.error("商品ID或出价金额格式不正确");
        }

        return biddingService.placeBid(shangpinId, bidPrice, username);
    }

    /**
     * 手动关拍（管理员）
     * 请求体: { "shangpinId": 商品ID }
     */
    @RequestMapping("/close")
    public R close(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        Object shangpinIdObj = params.get("shangpinId");
        if (shangpinIdObj == null) {
            return R.error("缺少商品ID");
        }

        Long shangpinId;
        try {
            shangpinId = Long.valueOf(shangpinIdObj.toString());
        } catch (NumberFormatException e) {
            return R.error("商品ID格式不正确");
        }

        return biddingService.closeAuction(shangpinId);
    }
}
