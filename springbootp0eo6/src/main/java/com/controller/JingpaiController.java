package com.controller;

import com.service.JingpaiService;
import com.utils.R;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;

/**
 * 竞拍管理
 * 关拍、定时关拍
 */
@RestController
@RequestMapping("/jingpai")
public class JingpaiController {

    @Autowired
    private JingpaiService jingpaiService;

    /**
     * 手动关拍（管理员）
     * POST /springbootp0eo6/jingpai/close?shangpinId=xxx
     */
    @RequestMapping("/close")
    public R close(@RequestParam Long shangpinId, HttpServletRequest request) {
        String result = jingpaiService.closeAuction(shangpinId);
        return R.ok(result);
    }

    /**
     * 手动触发批量关拍（管理员）
     * POST /springbootp0eo6/jingpai/closeExpired
     */
    @RequestMapping("/closeExpired")
    public R closeExpired(HttpServletRequest request) {
        String result = jingpaiService.closeExpiredAuctions();
        return R.ok(result);
    }

    /**
     * 定时关拍：每 60 秒扫描一次已过结盘时间的进行中拍卖，自动关拍
     * 无需人工干预，服务启动后自动执行
     */
    @Scheduled(fixedRate = 60000)
    public void scheduledClose() {
        jingpaiService.closeExpiredAuctions();
    }
}
