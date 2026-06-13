package com.service.impl;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.entity.*;
import com.service.*;
import com.dao.PaimaishangpinDao;
import com.utils.CommonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * 竞拍业务服务实现
 * 核心竞价逻辑：出价（行锁 + 事务）、关拍（自动生成订单）、定时关拍
 */
@Service("jingpaiService")
public class JingpaiServiceImpl implements JingpaiService {

    @Autowired
    private PaimaishangpinDao paimaishangpinDao;

    @Autowired
    private PaimaishangpinService paimaishangpinService;

    @Autowired
    private LishijingpaiService lishijingpaiService;

    @Autowired
    private JingpaidingdanService jingpaidingdanService;

    @Autowired
    private YonghuService yonghuService;

    /**
     * 自注入：让 closeExpiredAuctions 中调用 closeAuction 时走 Spring AOP 代理，
     * 保证每次 closeAuction 都拥有独立事务，一个失败不影响其他。
     */
    @Autowired
    @Lazy
    private JingpaiService self;

    /* ======================== 出价 ======================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String placeBid(Long shangpinId, Integer bidAmount, Long yonghuId) {

        // 1. 行锁获取商品，并发时第二个线程在此阻塞等待
        PaimaishangpinEntity product = paimaishangpinDao.selectForUpdate(shangpinId);
        if (product == null) {
            throw new EIException("拍卖商品不存在");
        }

        // 2. 校验活动状态
        if (!"进行中".equals(product.getHuodongzhuangtai())) {
            throw new EIException("当前拍卖状态为【" + product.getHuodongzhuangtai() + "】，不可出价");
        }

        // 3. 校验时间窗口
        Date now = new Date();
        if (product.getKaipanshijian() != null && now.before(product.getKaipanshijian())) {
            throw new EIException("拍卖尚未开始，开盘时间："
                    + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(product.getKaipanshijian()));
        }
        if (product.getJiepanshijian() != null && now.after(product.getJiepanshijian())) {
            // 超过结盘时间，自动关拍并拒绝出价
            self.closeAuction(shangpinId);
            throw new EIException("拍卖已过结盘时间，已自动关拍");
        }

        // 4. 计算当前最高价（无出价则取起拍价）
        Integer maxBid = paimaishangpinDao.selectMaxBid(shangpinId);
        Integer currentPrice = (maxBid != null) ? maxBid : product.getJiage();

        // 5. 最小加步（管理员未设则默认 1）
        Integer minStep = (product.getZuixiaojiabu() != null && product.getZuixiaojiabu() > 0)
                ? product.getZuixiaojiabu() : 1;

        // 6. 校验出价 >= 当前价 + 最小加步
        if (bidAmount < currentPrice + minStep) {
            throw new EIException("出价必须 >= " + (currentPrice + minStep)
                    + "（当前价 " + currentPrice + " + 最小加步 " + minStep + "）");
        }

        // 7. 查出价人信息
        YonghuEntity yonghu = yonghuService.selectById(yonghuId);
        if (yonghu == null) {
            throw new EIException("出价用户不存在");
        }

        // 8. 写入历史竞拍记录
        LishijingpaiEntity bid = new LishijingpaiEntity();
        bid.setId(new Date().getTime() + new Double(Math.floor(Math.random() * 1000)).longValue());
        bid.setShangpinid(shangpinId);
        bid.setShangpinmingcheng(product.getShangpinmingcheng());
        bid.setShangpinleixing(product.getShangpinleixing());
        bid.setRiqi(now);
        bid.setJiage(bidAmount);
        bid.setYonghuming(yonghu.getYonghuming());
        bid.setXingming(yonghu.getXingming());
        bid.setShouji(yonghu.getShouji());
        bid.setDizhi(yonghu.getDizhi());
        bid.setSfsh("是");
        lishijingpaiService.insert(bid);

        // 9. 同事务更新商品现价
        product.setJiage(bidAmount);
        paimaishangpinService.updateById(product);

        return "出价成功，当前价：" + bidAmount;
    }

    /* ======================== 关拍 ======================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String closeAuction(Long shangpinId) {

        // 行锁获取商品
        PaimaishangpinEntity product = paimaishangpinDao.selectForUpdate(shangpinId);
        if (product == null) {
            throw new EIException("拍卖商品不存在");
        }

        String status = product.getHuodongzhuangtai();
        if ("已结束".equals(status) || "流拍".equals(status)) {
            throw new EIException("该拍卖已关闭，当前状态：" + status);
        }

        // 查找最高出价（赢家）
        Integer maxBid = paimaishangpinDao.selectMaxBid(shangpinId);

        if (maxBid != null && maxBid > 0) {
            // 有出价 -> 成交，生成赢家订单
            createWinnerOrder(product, maxBid);
            product.setHuodongzhuangtai("已结束");
        } else {
            // 无人出价 -> 流拍
            product.setHuodongzhuangtai("流拍");
        }

        paimaishangpinService.updateById(product);
        return "拍卖已关闭，状态：" + product.getHuodongzhuangtai();
    }

    /* ======================== 定时关拍 ======================== */

    @Override
    public String closeExpiredAuctions() {
        // 查找所有进行中的拍卖
        EntityWrapper<PaimaishangpinEntity> wrapper = new EntityWrapper<>();
        wrapper.eq("huodongzhuangtai", "进行中");
        List<PaimaishangpinEntity> activeList = paimaishangpinService.selectList(wrapper);

        int closed = 0;
        int failed = 0;
        Date now = new Date();

        for (PaimaishangpinEntity p : activeList) {
            boolean expired = false;

            // 优先用结盘时间字段判断
            if (p.getJiepanshijian() != null && now.after(p.getJiepanshijian())) {
                expired = true;
            }

            // 兜底：尝试解析 huodongshijian 字符串中的结束日期
            if (!expired && p.getHuodongshijian() != null) {
                Date parsedEnd = parseEndDate(p.getHuodongshijian());
                if (parsedEnd != null && now.after(parsedEnd)) {
                    expired = true;
                }
            }

            if (expired) {
                try {
                    self.closeAuction(p.getId());
                    closed++;
                } catch (Exception e) {
                    failed++;
                }
            }
        }

        return "定时关拍完成：成功 " + closed + " 个，失败 " + failed + " 个";
    }

    /* ======================== 内部方法 ======================== */

    /**
     * 创建赢家订单
     */
    private void createWinnerOrder(PaimaishangpinEntity product, Integer winPrice) {
        // 查最后出价人
        EntityWrapper<LishijingpaiEntity> bidWrapper = new EntityWrapper<>();
        bidWrapper.eq("shangpinid", product.getId());
        bidWrapper.orderBy("jiage", false); // 降序
        bidWrapper.last("LIMIT 1");
        LishijingpaiEntity winnerBid = lishijingpaiService.selectOne(bidWrapper);

        if (winnerBid == null) {
            return;
        }

        // 查用户详情
        YonghuEntity winner = yonghuService.selectOne(
                new EntityWrapper<YonghuEntity>().eq("yonghuming", winnerBid.getYonghuming()));
        if (winner == null) {
            return;
        }

        // 生成竞拍订单
        JingpaidingdanEntity order = new JingpaidingdanEntity();
        order.setId(new Date().getTime() + new Double(Math.floor(Math.random() * 1000)).longValue());
        order.setDingdanbianhao(new SimpleDateFormat("yyyyMMddHHmmss").format(new Date())
                + CommonUtil.getRandomString(4));
        order.setShangpinmingcheng(product.getShangpinmingcheng());
        order.setShangpinleixing(product.getShangpinleixing());
        order.setChengjiaojiage(winPrice);
        order.setFaburiqi(new Date());
        order.setYonghuming(winner.getYonghuming());
        order.setXingming(winner.getXingming());
        order.setShouji(winner.getShouji());
        order.setYouxiang(winner.getYouxiang());
        order.setDizhi(winner.getDizhi());
        order.setIspay("未支付");
        jingpaidingdanService.insert(order);
    }

    /**
     * 尝试从 huodongshijian 字符串中解析结束日期
     * 支持格式：
     *   "2021-01-01 至 2021-02-01"
     *   "2021-01-01 ~ 2021-02-01"
     *   "2021-01-01 到 2021-02-01"
     *   "2021-02-01" （单日期视为结束日期）
     */
    private Date parseEndDate(String huodongshijian) {
        if (huodongshijian == null || huodongshijian.trim().isEmpty()) {
            return null;
        }
        String[] separators = {"至", "~", "到", "-"};
        for (String sep : separators) {
            // 避免把日期中间的 "-" 误当分隔符：只在非首字符位置匹配
            if ("-".equals(sep)) {
                // 用正则判断是否包含范围格式：日期-日期
                // 格式：yyyy-MM-dd - yyyy-MM-dd 不太常见，跳过
                continue;
            }
            if (huodongshijian.contains(sep)) {
                String[] parts = huodongshijian.split(sep);
                if (parts.length >= 2) {
                    String endStr = parts[parts.length - 1].trim();
                    return tryParseDate(endStr);
                }
            }
        }
        // 单日期
        return tryParseDate(huodongshijian.trim());
    }

    private Date tryParseDate(String dateStr) {
        String[] patterns = {"yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd", "yyyy/MM/dd"};
        for (String pattern : patterns) {
            try {
                return new SimpleDateFormat(pattern).parse(dateStr);
            } catch (Exception ignored) {
            }
        }
        return null;
    }
}
