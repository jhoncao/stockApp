package com.soulmate.data.imp;

import com.soulmate.util.Constants;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.Date;

public class StockAvailableSearch {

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
		String updateGoalPriceSql = "UPDATE soulmate_stock_strategy SET goalprice = ( his_highprice - (his_highprice - his_lowprice) * 0.618 ), goal05_price = ( his_highprice - (his_highprice - his_lowprice) * 0.5 ), goal038_price = ( his_highprice - (his_highprice - his_lowprice) * 0.38 )";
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
	 * 更新每支股票的目标价交易日到交易策略表，更新0.5目标价交易日和当前交易日之间，满足最高价>=0.5目标价+(0.38目标价-0.5目标价)*0.5条件的所有股票为舍弃
	 * @param conn
	 * @param specifiedDate 
	 * @throws SQLException
	 */
	public void updateGoalDay2StockStrategy(Connection conn, String specifiedDate) throws SQLException {
		Statement stmt = conn.createStatement();
		conn.setAutoCommit(false);// 设置数据手动提交，自己管理事务
		String updateGoalDayPriceSql = "UPDATE soulmate_stock_strategy sss,(SELECT ss.code ,ss.day FROM soulmate_stock ss INNER JOIN soulmate_stock_strategy sss ON ss.code = sss.code AND sss.his_highprice_day != '' AND  ss.DAY > sss.his_highprice_day AND ss.lowprice <= sss.goalprice GROUP BY ss.code) nss SET sss.goalprice_day = nss.day WHERE sss.code = nss.code";
		String updateGoal05DayPriceSql = "UPDATE soulmate_stock_strategy sss, (SELECT ss.code, ss.day FROM soulmate_stock ss INNER JOIN soulmate_stock_strategy sss ON ss.code = sss.code AND sss.his_highprice_day != '' AND ss.DAY > sss.his_highprice_day AND ss.lowprice <= sss.goal05_price GROUP BY ss.code) nss SET sss.goal05_price_day = nss.day WHERE sss.code = nss.code";
		stmt.addBatch(updateGoalDayPriceSql); //26秒
		stmt.addBatch(updateGoal05DayPriceSql);
		stmt.executeBatch();
		conn.commit();
		String updateBackhishpdayLowPriceSql = "UPDATE soulmate_stock_strategy SET is_delete = '1' WHERE CODE IN (SELECT a.code FROM (SELECT nnsss.code FROM soulmate_stock_strategy nnsss INNER JOIN (SELECT nss.code, MIN(nss.lowprice) back_hishpday_lowprice FROM (SELECT ss.code, ss.day, ss.lowprice FROM soulmate_stock ss INNER JOIN soulmate_stock_strategy sss ON ss.code = sss.code AND sss.is_delete='0' AND sss.his_highprice_day != '' AND ( ss.DAY > sss.his_highprice_day AND ss.DAY <= '" + specifiedDate +"' )) nss GROUP BY nss.code) nnss ON nnsss.code = nnss.code AND ( nnss.back_hishpday_lowprice >= nnsss.goal05_price || nnss.back_hishpday_lowprice <= nnsss.goalprice )) a)";
		String updateCurrDayLowPriceSql = "UPDATE soulmate_stock_strategy SET is_delete = '1' WHERE CODE IN (SELECT CODE FROM (SELECT sss.code FROM soulmate_stock_strategy sss INNER JOIN (SELECT CODE, lowprice FROM soulmate_stock WHERE DAY = ( CASE WHEN DAYOFWEEK('" + specifiedDate +"') = 7 THEN DATE_SUB( '" + specifiedDate +"', INTERVAL 1 DAY ) WHEN DAYOFWEEK('" + specifiedDate +"') = 1 THEN DATE_SUB( '" + specifiedDate +"', INTERVAL 2 DAY ) ELSE '" + specifiedDate +"' END )) ss ON sss.code = ss.code AND sss.is_delete='0' AND ss.lowprice > sss.goalprice * 1.12) a)";
		String update05BackRaiseGoalPriceSql = "UPDATE soulmate_stock_strategy SET is_delete='1' WHERE CODE IN ( SELECT a.code FROM ( SELECT nnsss.code FROM soulmate_stock_strategy nnsss  INNER JOIN  (SELECT  nss.code, MAX(nss.highprice) his_highprice  FROM (SELECT  ss.code, ss.day, ss.highprice  FROM soulmate_stock ss  INNER JOIN soulmate_stock_strategy sss  ON ss.code = sss.code AND sss.is_delete='0' AND  sss.goal05_price_day != '' AND ( ss.DAY > sss.goal05_price_day  AND ss.DAY <= '" + specifiedDate +"' )) nss  GROUP BY nss.code) nnss  ON nnsss.code = nnss.code  AND nnss.his_highprice >= ( nnsss.goal05_price + ( nnsss.goal038_price - nnsss.goal05_price ) * 0.5 ) ) a)";
		String updateHisLowBackHisHighSql = "UPDATE soulmate_stock_strategy SET is_delete='1' WHERE his_lowprice_day >= his_highprice_day AND is_delete='0'";
		
		stmt.execute(updateHisLowBackHisHighSql);
		conn.commit();	
		stmt.execute(updateBackhishpdayLowPriceSql);
		conn.commit();		
		stmt.execute(updateCurrDayLowPriceSql);
		conn.commit();		
		stmt.execute(update05BackRaiseGoalPriceSql);
		conn.commit();	

		stmt.close();
	}
	
	public void exportAvailableStockFile(Connection conn, String specifiedDate) throws SQLException {
		Statement stmt = conn.createStatement();
		conn.setAutoCommit(false);// 设置数据手动提交，自己管理事务
		String filePath = Constants.DATA_OUT + File.separator + specifiedDate.substring(0, specifiedDate.indexOf(" ")).replace("-", "") + ".csv";
		String exportAvailableStockFileSql = "SELECT sss.NAME '股票名',sss.CODE '股票代码', sss.his_highprice '历史最高价',LEFT(sss.his_highprice_day,10) '历史最高价日',sss.his_lowprice '历史最低价',LEFT(sss.his_lowprice_day,10) '历史最低价日', sss.goalprice '0.618价',LEFT(sss.goalprice_day,10) '0.618价日',sss.goal05_price '0.5价',LEFT(sss.goal05_price_day,10) '0.5价日', (sss.goal05_price + (sss.goal038_price - sss.goal05_price ) * 0.5) '0.5向上反弹价' FROM soulmate_stock_strategy sss,soulmate_stock ss WHERE sss.code = ss.code AND sss.is_delete = '0' AND ss.DAY = ( CASE WHEN DAYOFWEEK('" + specifiedDate +"') = 7 THEN DATE_SUB( '" + specifiedDate +"', INTERVAL 1 DAY ) WHEN DAYOFWEEK('" + specifiedDate +"') = 1 THEN DATE_SUB( '" + specifiedDate +"', INTERVAL 2 DAY ) ELSE '" + specifiedDate +"' END ) INTO OUTFILE '" + filePath + "' CHARACTER SET gbk FIELDS TERMINATED BY ',' OPTIONALLY ENCLOSED BY '\"\' LINES TERMINATED BY '\\n'";
		stmt.execute(exportAvailableStockFileSql);
		conn.commit();
		stmt.close();
	}
	
}
