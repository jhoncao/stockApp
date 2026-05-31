DROP TABLE IF EXISTS soulmate_stock;
CREATE TABLE `soulmate_stock` (
  `id` BIGINT(20) NOT NULL DEFAULT '0' COMMENT '序号',
  `name` CHAR(100)  NOT NULL COMMENT '股票名', 
  `code` CHAR(6)  NOT NULL COMMENT '股票代码', 
  `day` CHAR(20)  NOT NULL COMMENT '交易日',
  `openprice` DECIMAL(18,2) NOT NULL DEFAULT '0.00' COMMENT '开盘价',
  `highprice` DECIMAL(18,2) NOT NULL DEFAULT '0.00' COMMENT '日最高价',
  `lowprice` DECIMAL(18,2) NOT NULL DEFAULT '0.00' COMMENT '日最低价',
  `closeprice` DECIMAL(18,2) NOT NULL DEFAULT '0.00' COMMENT '收盘价',
  `tradevolume` BIGINT(20) DEFAULT '0' COMMENT '交易量',
  `tradeamount` DECIMAL(18,2) DEFAULT '0.00' COMMENT '交易额',
  `macddif` DECIMAL(18,2) DEFAULT '0.00' COMMENT '收盘价短期、长期指数平滑移动平均线间的差',
  `macddea` DECIMAL(18,2) DEFAULT '0.00' COMMENT 'DIFF线的M日指数平滑移动平均线',
  `macdmacd` DECIMAL(18,2) DEFAULT '0.00' COMMENT 'DIFF线与DEA线的差_组合性振荡指标',	
  `islimitup` CHAR(1) NULL DEFAULT '0' COMMENT '是否涨停', 
  `returnrate` DECIMAL(18,2) DEFAULT '0.00' COMMENT '收益率',  
  `downcloseprice` decimal(18,2) NULL DEFAULT 0.00 COMMENT '收盘价跌后价格',
  `upcloseprice` decimal(18,2) NULL DEFAULT 0.00 COMMENT '收盘价涨后价格',
  `upgapno` BIGINT(20) DEFAULT '0' COMMENT '跳空缺口序号',
  `upgappre1hightprice` DECIMAL(18,2) DEFAULT '0.00' COMMENT '跳空缺口1日前最高价+0.01',
  `fractallowno` BIGINT(20) DEFAULT '0' COMMENT '分形低点序号',
  `fractallowprice` DECIMAL(18,2) DEFAULT '0.00' COMMENT '分形低点价格',
  PRIMARY KEY (`id`)
);

-- 1.DIFF、DEA均为正，DIFF向上突破DEA，买入信号。
-- 2.DIFF、DEA均为负，DIFF向下跌破DEA，卖出信号。
-- 3.DEA线与K线发生背离，行情反转信号。
-- 4.分析MACD柱状线，由正变负，卖出信号；由负变正，买入信号。


CREATE INDEX idx_highprice ON soulmate_stock(highprice);
CREATE INDEX idx_lowprice ON soulmate_stock(lowprice);
CREATE INDEX idx_code ON soulmate_stock(code);
CREATE INDEX idx_day ON soulmate_stock(day);
CREATE INDEX idx_downcloseprice ON soulmate_stock(downcloseprice);
CREATE INDEX idx_upcloseprice ON soulmate_stock(upcloseprice);


DROP TABLE IF EXISTS soulmate_stock_strategy;
CREATE TABLE `soulmate_stock_strategy` (
  `id` BIGINT(20) NOT NULL DEFAULT '0' COMMENT '序号',
  `name` CHAR(100)  NOT NULL DEFAULT '' COMMENT '股票名',
  `code` CHAR(6)  NOT NULL DEFAULT '' COMMENT '股票代码',
  `his_highprice` DECIMAL(18,2) NOT NULL DEFAULT '0.00' COMMENT '历史最高价',
  `his_highprice_day` CHAR(20) DEFAULT '' COMMENT '历史最高价交易日',
  `his_lowprice` DECIMAL(18,2) NOT NULL DEFAULT '0.00' COMMENT '历史最低价',
  `his_lowprice_day` CHAR(20)  DEFAULT '' COMMENT '历史最低价交易日',
  `goalprice` DECIMAL(18,2) NOT NULL DEFAULT '0.00' COMMENT '目标价',
  `goalprice_day` CHAR(20)  DEFAULT '' COMMENT '目标价交易日',
  `goal_back30_highprice` DECIMAL(18,2) NOT NULL DEFAULT '0.00' COMMENT '目标日后30日最高价',
  `goal_back30_highprice_day` CHAR(20)  DEFAULT '' COMMENT '目标日后30日最高价交易日',
  `goal_back30_lowprice` DECIMAL(18,2) NOT NULL DEFAULT '0.00' COMMENT '目标日后30日最低价',
  `goal_back30_lowprice_day` CHAR(20)  DEFAULT '' COMMENT '目标日后30日最低价交易日',
  `goal_back30_hlowprice` decimal(18,2) NULL DEFAULT 0.00 COMMENT '目标日后30日最高价前最低价',
  `goal_back30_hlowprice_day` char(20) NULL DEFAULT '' COMMENT '目标日后30日最高价前最低价交易日',
  `goal05_price` DECIMAL(18,2) NULL DEFAULT 0.00 COMMENT '0.5目标价',
  `goal05_price_day` CHAR(20) NULL DEFAULT '' COMMENT '0.5目标价交易日',
  `goal038_price` DECIMAL(18,2) NULL DEFAULT 0.00 COMMENT '0.38目标价',
  `goal038_price_day` CHAR(20) NULL DEFAULT '' COMMENT '0.38目标价交易日',
  `is_delete` CHAR(1) NULL DEFAULT '0' COMMENT '是否删除',
  `goal0618_05_price_day` CHAR(20) NULL DEFAULT '' COMMENT '0.618日向0.5日最高价超过0.5的交易日',
  `goal05_038_price_day` CHAR(20) NULL DEFAULT '' COMMENT '0.5日向0.38日最高价超过0.38的交易日',
  `goal_back30_raiserate` DECIMAL(18,2) DEFAULT '0.00' COMMENT '目标日后30日涨幅',
  `goal_back30_fallrate` DECIMAL(18,2) DEFAULT '0.00' COMMENT '目标日后30日跌幅',
  PRIMARY KEY (`id`)
);


CREATE INDEX idx_code ON soulmate_stock_strategy(code);
CREATE INDEX idx_his_highprice ON soulmate_stock_strategy(his_highprice);
CREATE INDEX idx_his_lowprice ON soulmate_stock_strategy(his_lowprice);
CREATE INDEX idx_goalprice_day ON soulmate_stock_strategy(goalprice_day);
CREATE INDEX idx_goal_back30_highprice ON soulmate_stock_strategy(goal_back30_highprice);
CREATE INDEX idx_goal_back30_lowprice ON soulmate_stock_strategy(goal_back30_lowprice);
CREATE INDEX idx_goal05_price_day ON soulmate_stock_strategy(goal05_price_day);
CREATE INDEX idx_goal0618_05_price_day ON soulmate_stock_strategy(goal0618_05_price_day);
CREATE INDEX idx_goal05_038_price_day ON soulmate_stock_strategy(goal05_038_price_day);