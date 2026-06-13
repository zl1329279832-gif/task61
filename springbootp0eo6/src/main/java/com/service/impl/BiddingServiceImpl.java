package com.service.impl;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.dao.PaimaishangpinDao;
import com.entity.JingpaidingdanEntity;
import com.entity.LishijingpaiEntity;
import com.entity.PaimaishangpinEntity;
import com.entity.YonghuEntity;
import com.service.BiddingService;
import com.service.JingpaidingdanService;
import com.service.LishijingpaiService;
import com.service.YonghuService;
import com.utils.R;

@Service("biddingService")
public class BiddingServiceImpl implements BiddingService {

    private static final Logger logger = LoggerFactory.getLogger(BiddingServiceImpl.class);
    private static final String STATUS_ONGOING = "进行中";
    private static final String STATUS_ENDED = "已结束";
    private static final String STATUS_FAILED = "流拍";
    private static final int DEFAULT_MIN_INCREMENT = 1;

    @Autowired
    private PaimaishangpinDao paimaishangpinDao;

    @Autowired
    private LishijingpaiService lishijingpaiService;

    @Autowired
    private JingpaidingdanService jingpaidingdanService;

    @Autowired
    private YonghuService yonghuService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R placeBid(Long shangpinId, Integer bidPrice, String username) {
        if (shangpinId == null || bidPrice == null || username == null) {
            return R.error("参数不完整");
        }
        if (bidPrice <= 0) {
            return R.error("出价金额必须大于0");
        }

        // 行锁：SELECT ... FOR UPDATE，防止并发出价
        PaimaishangpinEntity shangpin = paimaishangpinDao.selectByIdForUpdate(shangpinId);
        if (shangpin == null) {
            return R.error("商品不存在");
        }

        // 校验活动状态
        if (!STATUS_ONGOING.equals(shangpin.getHuodongzhuangtai())) {
            return R.error("该拍卖活动未在进行中，无法出价");
        }

        // 校验活动时间窗口
        if (!isWithinAuctionWindow(shangpin.getHuodongshijian())) {
            return R.error("不在拍卖时间范围内，无法出价");
        }

        // 校验出价金额：至少比当前价高一个最小加价步长
        int minIncrement = shangpin.getZuidijiajia() != null ? shangpin.getZuidijiajia() : DEFAULT_MIN_INCREMENT;
        int currentPrice = shangpin.getJiage() != null ? shangpin.getJiage() : 0;
        if (bidPrice < currentPrice + minIncrement) {
            return R.error("出价金额不得低于 " + (currentPrice + minIncrement) + " 元（当前价 " + currentPrice + " + 最小加价 " + minIncrement + "）");
        }

        // 查询出价用户信息
        YonghuEntity user = yonghuService.selectOne(
                new EntityWrapper<YonghuEntity>().eq("yonghuming", username));
        if (user == null) {
            return R.error("用户不存在");
        }

        // 1. 更新商品现价
        shangpin.setJiage(bidPrice);
        paimaishangpinDao.updateById(shangpin);

        // 2. 写入历史竞拍记录
        LishijingpaiEntity record = new LishijingpaiEntity();
        record.setId(new Date().getTime() + (long)(Math.random() * 1000));
        record.setPaimaishangpinId(shangpinId);
        record.setShangpinmingcheng(shangpin.getShangpinmingcheng());
        record.setShangpinleixing(shangpin.getShangpinleixing());
        record.setRiqi(new Date());
        record.setJiage(bidPrice);
        record.setYonghuming(user.getYonghuming());
        record.setXingming(user.getXingming());
        record.setShouji(user.getShouji());
        record.setDizhi(user.getDizhi());
        record.setSfsh("是");
        record.setAddtime(new Date());
        lishijingpaiService.insert(record);

        // 3. 更新或创建竞拍订单（当前出价最高者的待确认订单）
        updateLeadingOrder(shangpin, user, bidPrice);

        logger.info("用户 {} 对商品 [{}] 出价 {} 成功", username, shangpin.getShangpinmingcheng(), bidPrice);
        return R.ok("出价成功").put("data", bidPrice);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R closeAuction(Long shangpinId) {
        if (shangpinId == null) {
            return R.error("商品ID不能为空");
        }

        // 行锁防止并发关拍
        PaimaishangpinEntity shangpin = paimaishangpinDao.selectByIdForUpdate(shangpinId);
        if (shangpin == null) {
            return R.error("商品不存在");
        }
        if (!STATUS_ONGOING.equals(shangpin.getHuodongzhuangtai())) {
            return R.error("该拍卖活动不在进行中，无法关拍");
        }

        // 查找该商品的最高出价记录
        LishijingpaiEntity topBid = getTopBid(shangpinId, shangpin.getShangpinmingcheng());

        if (topBid != null) {
            // 有出价：生成赢家订单，状态改为已结束
            generateWinnerOrder(shangpin, topBid);
            shangpin.setHuodongzhuangtai(STATUS_ENDED);
            logger.info("商品 [{}] 拍卖结束，赢家: {}，成交价: {}",
                    shangpin.getShangpinmingcheng(), topBid.getYonghuming(), topBid.getJiage());
        } else {
            // 无人出价：流拍
            shangpin.setHuodongzhuangtai(STATUS_FAILED);
            logger.info("商品 [{}] 流拍，无人出价", shangpin.getShangpinmingcheng());
        }

        paimaishangpinDao.updateById(shangpin);
        return R.ok("关拍成功，状态：" + shangpin.getHuodongzhuangtai());
    }

    @Override
    public void autoCloseExpiredAuctions() {
        // 查询所有进行中的拍卖
        List<PaimaishangpinEntity> ongoingList = paimaishangpinDao.selectList(
                new EntityWrapper<PaimaishangpinEntity>().eq("huodongzhuangtai", STATUS_ONGOING));

        if (ongoingList == null || ongoingList.isEmpty()) {
            return;
        }

        Date now = new Date();
        for (PaimaishangpinEntity item : ongoingList) {
            Date endTime = parseEndTime(item.getHuodongshijian());
            if (endTime != null && now.after(endTime)) {
                try {
                    closeAuction(item.getId());
                } catch (Exception e) {
                    logger.error("自动关拍商品 [{}] 失败: {}", item.getShangpinmingcheng(), e.getMessage());
                }
            }
        }
    }

    /**
     * 查找某商品的最高出价记录
     */
    private LishijingpaiEntity getTopBid(Long shangpinId, String shangpinmingcheng) {
        // 优先按商品ID查询（新流程写入的数据）
        EntityWrapper<LishijingpaiEntity> wrapper = new EntityWrapper<>();
        wrapper.eq("paimaishangpin_id", shangpinId)
               .orderBy("jiage", false)
               .last("LIMIT 1");
        LishijingpaiEntity topBid = lishijingpaiService.selectOne(wrapper);

        // 兼容旧数据：如果按ID没找到，回退按商品名称查
        if (topBid == null && shangpinmingcheng != null) {
            EntityWrapper<LishijingpaiEntity> fallback = new EntityWrapper<>();
            fallback.eq("shangpinmingcheng", shangpinmingcheng)
                    .orderBy("jiage", false)
                    .last("LIMIT 1");
            topBid = lishijingpaiService.selectOne(fallback);
        }
        return topBid;
    }

    /**
     * 生成赢家订单
     */
    private void generateWinnerOrder(PaimaishangpinEntity shangpin, LishijingpaiEntity topBid) {
        JingpaidingdanEntity order = new JingpaidingdanEntity();
        order.setId(new Date().getTime() + (long)(Math.random() * 1000));
        order.setDingdanbianhao(generateOrderNo());
        order.setShangpinmingcheng(shangpin.getShangpinmingcheng());
        order.setShangpinleixing(shangpin.getShangpinleixing());
        order.setChengjiaojiage(topBid.getJiage());
        order.setFaburiqi(new Date());
        order.setYonghuming(topBid.getYonghuming());
        order.setXingming(topBid.getXingming());
        order.setShouji(topBid.getShouji());
        order.setDizhi(topBid.getDizhi());
        order.setIspay("未支付");
        order.setAddtime(new Date());

        // 查用户补充邮箱
        YonghuEntity user = yonghuService.selectOne(
                new EntityWrapper<YonghuEntity>().eq("yonghuming", topBid.getYonghuming()));
        if (user != null) {
            order.setYouxiang(user.getYouxiang());
        }

        jingpaidingdanService.insert(order);
    }

    /**
     * 更新领先者订单：每次出价成功后，删除旧的待支付订单并创建新的
     */
    private void updateLeadingOrder(PaimaishangpinEntity shangpin, YonghuEntity user, Integer bidPrice) {
        // 删除该商品之前的未支付订单
        jingpaidingdanService.delete(
                new EntityWrapper<JingpaidingdanEntity>()
                        .eq("shangpinmingcheng", shangpin.getShangpinmingcheng())
                        .eq("ispay", "未支付"));

        // 创建新的领先者订单
        JingpaidingdanEntity order = new JingpaidingdanEntity();
        order.setId(new Date().getTime() + (long)(Math.random() * 1000));
        order.setDingdanbianhao(generateOrderNo());
        order.setShangpinmingcheng(shangpin.getShangpinmingcheng());
        order.setShangpinleixing(shangpin.getShangpinleixing());
        order.setChengjiaojiage(bidPrice);
        order.setFaburiqi(new Date());
        order.setYonghuming(user.getYonghuming());
        order.setXingming(user.getXingming());
        order.setShouji(user.getShouji());
        order.setDizhi(user.getDizhi());
        order.setYouxiang(user.getYouxiang());
        order.setIspay("未支付");
        order.setAddtime(new Date());
        jingpaidingdanService.insert(order);
    }

    /**
     * 判断当前时间是否在拍卖窗口内
     */
    private boolean isWithinAuctionWindow(String huodongshijian) {
        if (huodongshijian == null || huodongshijian.trim().isEmpty()) {
            return true; // 未配置时间范围则不做时间校验
        }
        Date[] range = parseTimeRange(huodongshijian);
        if (range == null) {
            return true; // 无法解析则放行，避免阻断业务
        }
        Date now = new Date();
        boolean afterStart = range[0] == null || !now.before(range[0]);
        boolean beforeEnd = range[1] == null || !now.after(range[1]);
        return afterStart && beforeEnd;
    }

    /**
     * 解析活动时间范围字符串，支持常见的中文分隔符
     */
    private Date[] parseTimeRange(String timeStr) {
        if (timeStr == null) return null;
        // 支持 "至"、"~"、"-"、"到" 等分隔符
        String[] parts = timeStr.split("\\s*(至|~|—|到)\\s*");
        if (parts.length < 2) {
            // 尝试用 " - " 分隔（避免和日期内的 - 冲突，要求前后有空格）
            parts = timeStr.split("\\s+-\\s+");
        }
        if (parts.length < 2) return null;

        Date start = parseDate(parts[0].trim());
        Date end = parseDate(parts[1].trim());
        // 如果结束日期只到天，把它推到当天 23:59:59
        if (end != null && !parts[1].trim().contains(":")) {
            end = new Date(end.getTime() + 24 * 3600 * 1000L - 1);
        }
        return new Date[]{start, end};
    }

    /**
     * 解析结束时间（用于定时关拍）
     */
    private Date parseEndTime(String huodongshijian) {
        Date[] range = parseTimeRange(huodongshijian);
        return range != null ? range[1] : null;
    }

    /**
     * 灵活解析日期字符串
     */
    private Date parseDate(String str) {
        if (str == null || str.trim().isEmpty()) return null;
        String[] patterns = {
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd HH:mm",
                "yyyy-MM-dd",
                "yyyy/MM/dd HH:mm:ss",
                "yyyy/MM/dd"
        };
        for (String pattern : patterns) {
            try {
                return new SimpleDateFormat(pattern).parse(str.trim());
            } catch (Exception ignore) {
            }
        }
        return null;
    }

    /**
     * 生成订单编号
     */
    private String generateOrderNo() {
        return new SimpleDateFormat("yyyyMMddHHmmssSSS").format(new Date())
                + String.format("%04d", (int)(Math.random() * 10000));
    }
}
