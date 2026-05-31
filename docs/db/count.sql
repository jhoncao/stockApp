--更新所有股票的每日是否涨停，收盘价涨跌价
UPDATE soulmate_stock SET islimitup = '1' WHERE highprice = closeprice;
UPDATE soulmate_stock SET downcloseprice = ROUND(closeprice * 0.9,2), upcloseprice = ROUND(closeprice * 1.1,2) WHERE LOCATE('ST',NAME)=0;
UPDATE soulmate_stock SET downcloseprice = ROUND(closeprice * 0.95,2), upcloseprice = ROUND(closeprice * 1.05,2) WHERE LOCATE('ST',NAME)>0;
--查出所有符合第二日最低价 = 第一日收盘价 * 0.9，第二日最高价 = 第一日收盘价 * 1.1，第二日最高价 = 第二日收盘价的股票，从第三天开始，找30个自然日内最高价，计算涨幅，跌幅，是否涨停
SELECT 
  ssc.name '股票名',
  ssc.code '股票代码',
  LEFT(ssc.n2day, 10) '第二日',
  ssc.n2closeprice '第二日收盘价',
  ssc.m30highprice '30交易日内最高价',
  ROUND(
    (
      ssc.m30highprice - ssc.n2closeprice
    ) / ssc.n2closeprice * 100,
    2
  ) '30交易日内涨幅(%)',
  ssc.m30lowprice '30交易日内最低价',
  ROUND(
    (
      ssc.m30lowprice - ssc.n2closeprice
    ) / ssc.n2closeprice * 100,
    2
  ) '30交易日内跌幅(%)',
  (
    CASE
      WHEN ssc.islimitup = '1' 
      THEN '是' 
      ELSE '否' 
    END
  ) '是否涨停' 
FROM
  (SELECT 
    ss.name,
    ss.code,
    ss.n2day,
    ss.n2closeprice,
    MAX(ss3.highprice) m30highprice,
    MIN(ss3.lowprice) m30lowprice,
    ss.islimitup 
  FROM
    (SELECT 
      ss2.id,
      ss1.name,
      ss1.code,
      ss1.day n1day,
      ss1.closeprice n1closeprice,
      ss1.downcloseprice,
      ss1.upcloseprice,
      ss2.day n2day,
      ss2.lowprice n2lowprice,
      ss2.highprice n2highprice,
      ss2.closeprice n2closeprice,
      ss2.islimitup 
    FROM
      soulmate_stock ss1 
      JOIN soulmate_stock ss2 
        ON ss1.code = ss2.code 
        AND ss1.id = ss2.id - 1 
        AND ss1.downcloseprice = ss2.lowprice 
        AND ss1.upcloseprice = ss2.highprice 
        AND (
          CASE
            WHEN LOCATE('ST', ss1.NAME) > 0 
            THEN ss2.islimitup = '1' 
            ELSE 1 = 1 
          END
        )) ss 
    JOIN soulmate_stock ss3 
      ON ss.code = ss3.code 
      AND ss3.id > ss.id 
      AND ss3.id <= ss.id + 30 
  GROUP BY ss.code,
    ss.n2day) ssc 
    
--查询可用预测股票列表----
SELECT 
  NAME '股票名',CODE '股票代码',
  his_highprice '历史最高价',LEFT(his_highprice_day,10) '历史最高价日',his_lowprice '历史最低价',LEFT(his_lowprice_day,10) '历史最低价日',
  goalprice '0.618价',LEFT(goalprice_day,10) '0.618价日',goal05_price '0.5价',LEFT(goal05_price_day,10) '0.5价日',
  (goal05_price + (goal038_price - goal05_price ) * 0.5) '0.5向上反弹价'
FROM soulmate_stock_strategy WHERE is_delete = '0'
 
-- 查询30日内成功股票数 占 30日内存在交易的股票数 比率
SELECT SUM(CASE WHEN goalprice < goal_back30_highprice THEN 1 ELSE 0 END) '30日内成功股票数(0.618价<30日最高价)',
SUM(CASE WHEN goal_back30_highprice > 0 THEN 1 ELSE 0 END) '30日内存在交易的股票数',
CONVERT((SUM(CASE WHEN goalprice < goal_back30_highprice THEN 1 ELSE 0 END)/SUM(CASE WHEN goal_back30_highprice > 0 THEN 1 ELSE 0 END))*100,DECIMAL(10,2)) '成功率%'
FROM soulmate_stock_strategy where is_delete = '0';

-- 统计30日内存在交易的股票总数，上涨和下跌在10，20三档的数量
SELECT SUM(CASE WHEN goal_back30_highprice > 0 THEN 1 ELSE 0 END) '股票总数', 
SUM(CASE WHEN goal_back30_raiserate < 10 AND goal_back30_highprice >0 THEN 1 ELSE 0 END) '上涨小于10%股票数',
SUM(CASE WHEN goal_back30_raiserate BETWEEN 10 AND 20 THEN 1 ELSE 0 END) '上涨10-20%股票数',
SUM(CASE WHEN goal_back30_raiserate > 20 THEN 1 ELSE 0 END) '上涨大于20%股票数',
SUM(CASE WHEN goal_back30_fallrate < 10 AND goal_back30_highprice >0 THEN 1 ELSE 0 END) '下跌小于10%股票数',
SUM(CASE WHEN goal_back30_fallrate BETWEEN 10 AND 20 THEN 1 ELSE 0 END) '下跌10-20%股票数',
SUM(CASE WHEN goal_back30_fallrate > 20 THEN 1 ELSE 0 END) '下跌大于20%股票数'
FROM soulmate_stock_strategy where is_delete = '0';

-- 统计30日内上涨，下跌在10，20三档区间的占比
SELECT 
  CONVERT(count_rate.raise_lessthan10 / count_rate.stock_count * 100,DECIMAL(10,2)) '上涨小于10%股票占比',
  CONVERT(count_rate.raise_10_20 / count_rate.stock_count * 100,DECIMAL(10,2)) '上涨10-20%股票占比',
  CONVERT(count_rate.raise_greaterthan20 / count_rate.stock_count * 100,DECIMAL(10,2)) '上涨大于20%股票占比',
  CONVERT(count_rate.fall_lessthan10 / count_rate.stock_count*100,DECIMAL(10,2)) '下跌小于10%股票占比',
  CONVERT(count_rate.fall_10_20 / count_rate.stock_count*100,DECIMAL(10,2)) '下跌10-20%股票占比',
  CONVERT(count_rate.fall_greaterthan20 / count_rate.stock_count*100,DECIMAL(10,2)) '下跌大于20%股票占比' 
FROM (SELECT 
  SUM( CASE WHEN goal_back30_highprice > 0 THEN 1 ELSE 0 END) stock_count,
  SUM(CASE  WHEN goal_back30_raiserate < 10 AND goal_back30_highprice > 0 THEN 1 ELSE 0 END) raise_lessthan10,
  SUM(CASE  WHEN goal_back30_raiserate BETWEEN 10 AND 20 THEN 1 ELSE 0 END) raise_10_20,
  SUM(CASE  WHEN goal_back30_raiserate > 20 THEN 1 ELSE 0 END) raise_greaterthan20,
  SUM(CASE  WHEN goal_back30_fallrate < 10 AND goal_back30_highprice > 0 THEN 1 ELSE 0 END) fall_lessthan10,
  SUM(CASE  WHEN goal_back30_fallrate BETWEEN 10 AND 20 THEN 1 ELSE 0 END) fall_10_20,
  SUM(CASE  WHEN goal_back30_fallrate > 20 THEN 1 ELSE 0 END) fall_greaterthan20 
  FROM soulmate_stock_strategy WHERE is_delete = '0') AS count_rate;

-- 导出所有存在交易股票
SELECT 
  NAME '股票名',CODE '股票代码',
  his_highprice '历史最高价',LEFT(his_highprice_day,10) '历史最高价日',his_lowprice '历史最低价',LEFT(his_lowprice_day,10) '历史最低价日',
  goalprice '0.618价',LEFT(goalprice_day,10) '0.618价日',goal05_price '0.5价',LEFT(goal05_price_day,10) '0.5价日',
  goal_back30_highprice '30日内最高价',LEFT(goal_back30_highprice_day,10) '30日内最高价日',goal_back30_hlowprice '30日内最高价向前最低价',
  (goal05_price + (goal038_price - goal05_price ) * 0.5) '0.5向上反弹价', 
  (CASE WHEN goalprice < goal_back30_highprice AND goalprice!=0 AND goal_back30_highprice!=0 AND is_delete='0' THEN '1成功' WHEN goalprice >= goal_back30_highprice AND goalprice!=0 AND goal_back30_highprice!=0 AND is_delete='0' THEN '0失败' ELSE '3舍弃' END) STATUS,
  goal_back30_raiserate '上涨率',goal_back30_fallrate '下跌率' 
FROM soulmate_stock_strategy ORDER BY STATUS

---------------------------------------------------------------------------------------------------------------------------------------------------------

-- 导出所有交易成功股票
SELECT 
  NAME '股票名',CODE '股票代码',
  his_highprice '历史最高价',LEFT(his_highprice_day,10) '历史最高价日',his_lowprice '历史最低价',LEFT(his_lowprice_day,10) '历史最低价日',
  goalprice '0.618价',LEFT(goalprice_day,10) '0.618价日',goal05_price '0.5价',LEFT(goal05_price_day,10) '0.5价日',
  goal_back30_highprice '30日内最高价',LEFT(goal_back30_highprice_day,10) '30日内最高价日',goal_back30_hlowprice '30日内最高价向前最低价',
  (goal05_price + (goal038_price - goal05_price ) * 0.5) '0.5向上反弹价', 
  (CASE WHEN goalprice < goal_back30_highprice AND goalprice!=0 AND goal_back30_highprice!=0 THEN '成功' WHEN goalprice >= goal_back30_highprice AND goalprice!=0 AND goal_back30_highprice!=0 THEN '失败' ELSE '舍弃' END) '交易状态',
  goal_back30_raiserate '上涨率',goal_back30_fallrate '下跌率' 
FROM soulmate_stock_strategy WHERE goalprice < goal_back30_highprice AND goalprice!=0 AND goal_back30_highprice!=0 AND is_delete='0'

-- 导出所有交易失败股票
SELECT 
  NAME '股票名',CODE '股票代码',
  his_highprice '历史最高价',LEFT(his_highprice_day,10) '历史最高价日',his_lowprice '历史最低价',LEFT(his_lowprice_day,10) '历史最低价日',
  goalprice '0.618价',LEFT(goalprice_day,10) '0.618价日',goal05_price '0.5价',LEFT(goal05_price_day,10) '0.5价日',
  goal_back30_highprice '30日内最高价',LEFT(goal_back30_highprice_day,10) '30日内最高价日',goal_back30_hlowprice '30日内最高价向前最低价',
  (goal05_price + (goal038_price - goal05_price ) * 0.5) '0.5向上反弹价', 
  (CASE WHEN goalprice < goal_back30_highprice AND goalprice!=0 AND goal_back30_highprice!=0 THEN '成功' WHEN goalprice >= goal_back30_highprice AND goalprice!=0 AND goal_back30_highprice!=0 THEN '失败' ELSE '舍弃' END) '交易状态',
  goal_back30_raiserate '上涨率',goal_back30_fallrate '下跌率' 
FROM soulmate_stock_strategy WHERE goalprice >= goal_back30_highprice AND goalprice!=0 AND goal_back30_highprice!=0 AND is_delete='0'