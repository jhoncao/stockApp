package com.soulmate.data.imp;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.Date;

public class StockDailyCountTools809 {
	int bufferSize = 20 * 1024 * 1024;// 设读取文件的缓存为20MB

	
	/**
	 * 更新每支股票的历史最高价及交易日，历史最低价及交易日，目标价到交易策略表
	 * @param conn
	 * @param specifiedDate 
	 * @throws SQLException
	 */
	public void updateMaxMinGoalPrice2StockStrategy(Connection conn, String specifiedDate) throws SQLException {
		SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");//设置日期格式
		System.out.println(df.format(new Date()) + " 开始更新历史最高最低价数据........");
		long timeTestStart = System.currentTimeMillis();// 记录开始时间
		Statement stmt = conn.createStatement();
		conn.setAutoCommit(false);// 设置数据手动提交，自己管理事务
		String updateMaxMinPriceSql = "UPDATE soulmate_stock_strategy sss,(SELECT CODE,MAX(highprice) his_highprice, MIN(lowprice) his_lowprice FROM soulmate_stock GROUP BY CODE) ss SET sss.his_highprice = ss.his_highprice,sss.his_lowprice = ss.his_lowprice WHERE sss.code = ss.code";
		String updateMaxPriceDaySql = "UPDATE soulmate_stock_strategy nsss, (SELECT ss.code, ss.day FROM soulmate_stock ss INNER JOIN soulmate_stock_strategy sss ON sss.code = ss.code AND sss.his_highprice = ss.highprice) nss SET nsss.his_highprice_day = nss.day WHERE nsss.code = nss.code";
		String updateMinPriceDaySql = "UPDATE soulmate_stock_strategy nsss,(SELECT ss.code,ss.day FROM soulmate_stock ss INNER JOIN soulmate_stock_strategy sss ON sss.code = ss.code AND sss.his_lowprice = ss.lowprice) nss SET nsss.his_lowprice_day = nss.day WHERE nsss.code = nss.code";
		String updateGoalPriceSql = "UPDATE soulmate_stock_strategy SET goalprice = ( his_highprice - (his_highprice - his_lowprice) * 0.809 ), goal05_price = ( his_highprice - (his_highprice - his_lowprice) * 0.618 ), goal038_price = ( his_highprice - (his_highprice - his_lowprice) * 0.5 )";
		stmt.addBatch(updateMaxMinPriceSql); 
		stmt.executeBatch();
		conn.commit();
		long timeTestEnd = System.currentTimeMillis();// 记录结束时间
		long time = timeTestEnd - timeTestStart;
		long secondTime = time / 1000;
		System.out.println(df.format(new Date()) + " 更新历史最高最低价数据共消耗:" + secondTime + "秒"); //21秒
		System.out.println(df.format(new Date()) + " 开始更新历史最高价交易日,历史最低价交易日数据........");
		timeTestStart = System.currentTimeMillis();// 记录开始时间
		stmt.addBatch(updateMaxPriceDaySql); //更新历史最高价交易日
		stmt.addBatch(updateMinPriceDaySql);//更新历史最低价交易日
		stmt.executeBatch();
		conn.commit();
		timeTestEnd = System.currentTimeMillis();// 记录结束时间
		time = timeTestEnd - timeTestStart;
		secondTime = time / 1000;
		System.out.println(df.format(new Date()) + " 更新历史最高价交易日,历史最低价交易日数据:" + secondTime + "秒");//303秒
		System.out.println(df.format(new Date()) + " 开始更新目标价数据........");
		timeTestStart = System.currentTimeMillis();// 记录开始时间
		stmt.addBatch(updateGoalPriceSql); //更新目标价
		stmt.executeBatch();
		conn.commit();
		stmt.close();
		timeTestEnd = System.currentTimeMillis();// 记录结束时间
		time = timeTestEnd - timeTestStart;
		secondTime = time / 1000;
		System.out.println(df.format(new Date()) + " 更新目标价数据:" + secondTime + "秒");
	}
	
	/**
	 * 更新每支股票的目标价交易日到交易策略表，更新0.618目标价交易日和目标价交易日之间，满足最高价>=0.618目标价+(0.5目标价-0.618目标价)*0.618条件的所有股票为舍弃
	 * @param conn
	 * @param specifiedDate 
	 * @throws SQLException
	 */
	public void updateGoalDay2StockStrategy(Connection conn, String specifiedDate) throws SQLException {
		Statement stmt = conn.createStatement();
		conn.setAutoCommit(false);// 设置数据手动提交，自己管理事务
		String updateGoalDayPriceSql = "UPDATE soulmate_stock_strategy sss,(SELECT ss.code ,ss.day FROM soulmate_stock ss INNER JOIN soulmate_stock_strategy sss ON ss.code = sss.code AND ss.DAY > sss.his_highprice_day AND ss.lowprice <= sss.goalprice GROUP BY ss.code) nss SET sss.goalprice_day = nss.day WHERE sss.code = nss.code";
		String updateGoal05DayPriceSql = "UPDATE soulmate_stock_strategy sss, (SELECT ss.code, MIN(ss.day) day FROM soulmate_stock ss INNER JOIN soulmate_stock_strategy sss ON ss.code = sss.code AND sss.goalprice_day != '' AND ss.DAY > sss.his_highprice_day AND ss.lowprice <= sss.goal05_price GROUP BY ss.code) nss SET sss.goal05_price_day = nss.day WHERE sss.code = nss.code";
		String updateGoal038DayPriceSql = "UPDATE soulmate_stock_strategy sss, (SELECT ss.code, MIN(ss.day) day FROM soulmate_stock ss INNER JOIN soulmate_stock_strategy sss ON ss.code = sss.code AND sss.goalprice_day != '' AND ss.day > sss.his_highprice_day AND ss.lowprice <= sss.goal038_price GROUP BY ss.code) nss SET sss.goal038_price_day = nss.day WHERE sss.code = nss.code";
		stmt.addBatch(updateGoalDayPriceSql); //26秒
		stmt.addBatch(updateGoal05DayPriceSql);
		stmt.addBatch(updateGoal038DayPriceSql);
		stmt.executeBatch();
		conn.commit();
		
		String updateGoal0618_05DayPriceSql = "UPDATE soulmate_stock_strategy sss, (SELECT ss.code, MAX(ss.day) day FROM soulmate_stock ss INNER JOIN soulmate_stock_strategy sss ON ss.code = sss.code AND sss.goal05_price_day != '' AND sss.goalprice_day != '' AND ss.day > sss.goal05_price_day AND ss.day < sss.goalprice_day AND ss.highprice >= sss.goal05_price GROUP BY ss.code) nss SET sss.goal0618_05_price_day = nss.day WHERE sss.code = nss.code";
		String updateGoal05_038DayPriceSql = "UPDATE soulmate_stock_strategy sss, (SELECT ss.code, MAX(ss.day) day FROM soulmate_stock ss INNER JOIN soulmate_stock_strategy sss ON ss.code = sss.code AND ss.day > sss.goal038_price_day AND ss.day < sss.goal05_price_day AND sss.goal038_price_day != '' AND sss.goal05_price_day != '' AND ss.highprice >= sss.goal038_price GROUP BY ss.code) nss SET sss.goal05_038_price_day = nss.day WHERE sss.code = nss.code";
		stmt.addBatch(updateGoal0618_05DayPriceSql);
		stmt.addBatch(updateGoal05_038DayPriceSql);
		stmt.executeBatch();
		conn.commit();
		
		
		String update05BackRaiseGoalPriceSql = "UPDATE soulmate_stock_strategy SET is_delete='1' WHERE CODE IN ( SELECT a.code FROM ( SELECT nnsss.code FROM soulmate_stock_strategy nnsss  INNER JOIN  (SELECT  nss.code, MAX(nss.highprice) his_highprice  FROM (SELECT  ss.code, ss.day, ss.highprice  FROM soulmate_stock ss  INNER JOIN soulmate_stock_strategy sss  ON ss.code = sss.code  AND sss.goal05_price_day != '' AND sss.goalprice_day != '' AND ( ss.DAY > sss.goal05_price_day  AND ss.DAY <= sss.goalprice_day )) nss  GROUP BY nss.code) nnss  ON nnsss.code = nnss.code  AND nnss.his_highprice >= ( nnsss.goal05_price + ( nnsss.goal038_price - nnsss.goal05_price ) * 0.618 ) ) a)";
		String update0618Back05LowPriceSql = "UPDATE soulmate_stock_strategy SET is_delete = '1' WHERE CODE IN (SELECT a.code FROM (SELECT nnsss.code FROM soulmate_stock_strategy nnsss INNER JOIN (SELECT nss.code, MIN(nss.lowprice) his_lowprice FROM (SELECT ss.code, ss.day, ss.lowprice FROM soulmate_stock ss INNER JOIN soulmate_stock_strategy sss ON ss.code = sss.code AND ( sss.goal0618_05_price_day != '' AND sss.goal05_price_day != '' AND ss.DAY > sss.goal05_price_day AND ss.DAY <= sss.goal0618_05_price_day )) nss GROUP BY nss.code) nnss ON nnsss.code = nnss.code AND nnss.his_lowprice <= ( nnsss.goal05_price - ( nnsss.goal05_price - nnsss.goalprice ) * 0.8 )) a)";
		String update05Back038LowPriceSql = "UPDATE soulmate_stock_strategy SET is_delete = '1' WHERE CODE IN (SELECT a.code FROM (SELECT nnsss.code FROM soulmate_stock_strategy nnsss INNER JOIN (SELECT nss.code, MIN(nss.lowprice) his_lowprice FROM (SELECT ss.code, ss.day, ss.lowprice FROM soulmate_stock ss INNER JOIN soulmate_stock_strategy sss ON ss.code = sss.code AND ( sss.goal05_038_price_day != '' AND sss.goal038_price_day != '' AND ss.DAY > sss.goal038_price_day AND ss.DAY <= sss.goal05_038_price_day )) nss GROUP BY nss.code) nnss ON nnsss.code = nnss.code AND nnss.his_lowprice <= ( nnsss.goal038_price - ( nnsss.goal038_price - nnsss.goal05_price ) * 0.8 )) a)";
		String updateHisLowBackHisHighSql = "UPDATE soulmate_stock_strategy SET is_delete='1' WHERE his_lowprice_day >= his_highprice_day";
		
		stmt.addBatch(update05BackRaiseGoalPriceSql);
		stmt.addBatch(updateHisLowBackHisHighSql);
		stmt.addBatch(update0618Back05LowPriceSql);
		stmt.addBatch(update05Back038LowPriceSql);
		stmt.executeBatch();
		conn.commit();
		stmt.close();
	}
	
	/**
	 * 更新每支股票的目标交易日后30日内最高价及交易日，最低价及交易日，涨幅和跌幅数据到交易策略表
	 * @param conn
	 * @param specifiedDate 
	 * @throws SQLException
	 */
	public void updateGoalDayBack30MaxMinPrice2StockStrategy(Connection conn, String specifiedDate) throws SQLException {
		SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");//设置日期格式
		System.out.println(df.format(new Date()) + " 开始更新目标交易日后30日内最高最低价数据........");
		long timeTestStart = System.currentTimeMillis();// 记录开始时间
		Statement stmt = conn.createStatement();
		conn.setAutoCommit(false);// 设置数据手动提交，自己管理事务
//		String updateGoalDayBack30MaxMinPriceSql = "UPDATE soulmate_stock_strategy nsss,(SELECT nss.code,MAX(nss.highprice) his_highprice, MIN(nss.lowprice) his_lowprice FROM ( SELECT ss.code,ss.day,ss.highprice,ss.lowprice FROM soulmate_stock ss INNER JOIN soulmate_stock_strategy sss ON ss.code = sss.code AND sss.goalprice_day != '' AND (DATE_FORMAT(ss.DAY,'%Y-%m-%d') BETWEEN DATE_FORMAT(sss.goalprice_day,'%Y-%m-%d') AND DATE_ADD(DATE_FORMAT(sss.goalprice_day,'%Y-%m-%d'),INTERVAL 42 DAY)) AND ss.day <= DATE_SUB(DATE_FORMAT('2017-12-01','%Y-%m-%d'),INTERVAL 40 DAY) ) nss GROUP BY nss.code)  nnss SET nsss.goal_back30_highprice = nnss.his_highprice,nsss.goal_back30_lowprice = nnss.his_lowprice where nsss.code = nnss.code";
		String updateGoalDayBack30MaxPriceSql = "UPDATE soulmate_stock_strategy nsss,(SELECT nss.code,MAX(nss.highprice) his_highprice FROM ( SELECT ss.code,ss.day,ss.highprice,ss.lowprice FROM soulmate_stock ss INNER JOIN soulmate_stock_strategy sss ON ss.code = sss.code AND (DATE_FORMAT(ss.DAY,'%Y-%m-%d') BETWEEN DATE_ADD(DATE_FORMAT(sss.goalprice_day,'%Y-%m-%d'),INTERVAL 1 DAY) AND DATE_ADD(DATE_FORMAT(sss.goalprice_day,'%Y-%m-%d'),INTERVAL 30 DAY)) AND ss.day < DATE_SUB('" + specifiedDate +"',INTERVAL 30 DAY) ) nss GROUP BY nss.code)  nnss SET nsss.goal_back30_highprice = nnss.his_highprice WHERE nsss.code = nnss.code";
		String updateGoalDayBack30MaxPriceDaySql = "UPDATE soulmate_stock_strategy nsss,(SELECT sss.code,ss.day FROM soulmate_stock_strategy sss INNER JOIN soulmate_stock ss ON sss.code = ss.code AND sss.goal_back30_highprice = ss.highprice) nss SET nsss.goal_back30_highprice_day = nss.day WHERE nsss.code = nss.code AND nsss.goal_back30_highprice >0 AND (DATE_FORMAT(nss.DAY,'%Y-%m-%d') BETWEEN DATE_FORMAT(nsss.goalprice_day,'%Y-%m-%d') AND DATE_ADD(DATE_FORMAT(nsss.goalprice_day,'%Y-%m-%d'),INTERVAL 30 DAY))";
		String updateGoalDayBack30MaxForwardMinPriceSql = "UPDATE soulmate_stock_strategy nsss,(SELECT nss.code,MIN(nss.lowprice) his_lowprice FROM (SELECT ss.code,ss.day,ss.lowprice FROM soulmate_stock ss INNER JOIN soulmate_stock_strategy sss ON ss.code = sss.code AND ( DATE_FORMAT(ss.DAY, '%Y-%m-%d') BETWEEN DATE_FORMAT(sss.goalprice_day, '%Y-%m-%d') AND DATE_FORMAT( sss.goal_back30_highprice_day,  '%Y-%m-%d' ))) nss GROUP BY nss.code) nnss SET nsss.goal_back30_hlowprice = nnss.his_lowprice WHERE nsss.code = nnss.code";
//		String updateGoalDayBack30MinPriceDaySql = "UPDATE soulmate_stock_strategy nsss,(SELECT sss.code,ss.day FROM soulmate_stock_strategy sss INNER JOIN soulmate_stock ss ON sss.code = ss.code AND sss.goal_back30_lowprice = ss.lowprice) nss SET nsss.goal_back30_lowprice_day = nss.day WHERE nsss.code = nss.code AND nsss.goalprice_day != '' AND nsss.goal_back30_highprice >0 AND nsss.goal_back30_lowprice >0";
//		String updateRaiseFallRateSql = "UPDATE soulmate_stock_strategy SET goal_back30_raiserate = ((goal_back30_highprice - goalprice)/goalprice * 100), goal_back30_fallrate = ((goalprice - goal_back30_lowprice)/goalprice * 100) where goalprice_day != '' AND goal_back30_highprice >0 AND goal_back30_lowprice >0";
		String updateRaiseFallRateSql = "UPDATE soulmate_stock_strategy SET goal_back30_raiserate = (( goal_back30_highprice - goalprice ) / goalprice * 100 ), goal_back30_fallrate = ((goalprice - goal_back30_hlowprice) / goalprice * 100 ) WHERE goal_back30_highprice > 0 AND goal_back30_hlowprice > 0";

		stmt.addBatch(updateGoalDayBack30MaxPriceSql);
		stmt.executeBatch();
		conn.commit();
		long timeTestEnd = System.currentTimeMillis();// 记录结束时间
		long time = timeTestEnd - timeTestStart;
		long secondTime = time / 1000;
		System.out.println(df.format(new Date()) + " 更新目标交易日后30日内最高最低价数据共消耗:" + secondTime + "秒");  //更新目标交易日后30日内最高最低价 32秒
		System.out.println(df.format(new Date()) + " 开始更新目标交易日后30日内最高价交易日,目标交易日后30日内最低价交易日数据........");
		timeTestStart = System.currentTimeMillis();// 记录开始时间
		stmt.addBatch(updateGoalDayBack30MaxPriceDaySql); //更新目标交易日后30日内最高价交易日
		stmt.executeBatch();
		conn.commit();
		timeTestEnd = System.currentTimeMillis();// 记录结束时间
		time = timeTestEnd - timeTestStart;
		secondTime = time / 1000;
		System.out.println(df.format(new Date()) + " 更新目标交易日后30日内最高价交易日数据:" + secondTime + "秒");//49秒
		
		System.out.println(df.format(new Date()) + " 开始更新目标价交易日到30日内最高价交易日间的最低价数据........");
		stmt.addBatch(updateGoalDayBack30MaxForwardMinPriceSql);//更新目标价交易日到30日内最高价交易日间的最低价
		stmt.executeBatch();
		conn.commit();
		timeTestEnd = System.currentTimeMillis();// 记录结束时间
		time = timeTestEnd - timeTestStart;
		secondTime = time / 1000;
		System.out.println(df.format(new Date()) + " 更新目标价交易日到30日内最高价交易日间的最低价数据:" + secondTime + "秒");//49秒		
		
		System.out.println(df.format(new Date()) + " 开始更新上涨空间，下跌空间数据........");
		timeTestStart = System.currentTimeMillis();// 记录开始时间
		stmt.addBatch(updateRaiseFallRateSql); //更新上涨空间和下跌空间数据
		stmt.executeBatch();
		conn.commit();
		stmt.close();
		timeTestEnd = System.currentTimeMillis();// 记录结束时间
		time = timeTestEnd - timeTestStart;
		secondTime = time / 1000;
		System.out.println(df.format(new Date()) + " 更新上涨空间，下跌空间数据:" + secondTime + "秒");
	}	
}
