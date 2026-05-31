/**
*@Project Name：stockforecast
*@Package Name：com.soulmate.data.imp
*@File Name：StockTxtData2DBTable.java
*@Date：2017年12月9日-下午5:13:18
*@Copyright (c)2017 soulmate Inc. All rights reserved.
*@Attention：本内容仅限于Soulmate内部传阅，禁止外泄以及用于其他的商业目的
*/

package com.soulmate.data.imp;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Scanner;

import com.soulmate.util.DateUtils;

/**
 * @Class Name：StockCount
 * @Class Description：<br />
 * @Creator：caojianmiao @Modifier：
 * @Modify Date：2017年12月9日 下午5:13:18 @Description：
 */

public class StockDailyCount809 {
	private static StockDataImport stockDataImport = new StockDataImport();
	private static Connection conn = DatabaseConnect.getConnection();
	private static StockDailyCountTools809 stockHistoryCountValidate = new StockDailyCountTools809();
	private static Scanner scanner = null;
	private static String specifiedDate = "";


	private static class FindTxTAVisitor extends SimpleFileVisitor<Path> {
		private static long id = 10000000;
		private static long stockNo = 0;

		@Override
		/**
		 * 导入故事20000年1月1日到2017年12月1日，3447支股票739万8287条日线数据到stock表， 本机约需395秒7分钟左右
		 */
		public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
			try {

				id = stockDataImport.readDailyFile2DBStock(conn, file.toString(), id, specifiedDate);
				++stockNo;
			} catch (SQLException e) {
				e.printStackTrace();
			}
			return FileVisitResult.CONTINUE;
		}

	}
	
	private static class FindTxTBVisitor extends SimpleFileVisitor<Path> {
		private static long id = 10000000;
		private static long stockNo = 0;

		@Override
		/**
		 * 导入3447多支股票到stock_strategy表，只导入股票名，股票代码。约需27秒（共3460指股票，其中13支股票无数据）
		 */
		public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
			try {

				id = stockDataImport.readDailyFile2DBStockStrategy(conn, file.toString(), id);
				++stockNo;
			} catch (SQLException e) {
				e.printStackTrace();
			}
			return FileVisitResult.CONTINUE;
		}

	}	

	/**
	 * @param args
	 * @throws SQLException 
	 */
	public static void main(String[] args) throws IOException, SQLException {
		do {
			System.out.println("请按 2018-01-01格式输入指定交易日期"); 
			scanner = new Scanner(System.in);
			specifiedDate = scanner.nextLine();
		}while (null != specifiedDate && !specifiedDate.isEmpty() && !DateUtils.isValidDate(specifiedDate));
		
		SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");//设置日期格式
		String totalStartTime = df.format(new Date());
		
		if(null != specifiedDate && !specifiedDate.isEmpty()){
			specifiedDate = DateUtils.dateformat(specifiedDate+" 00:00:00", "yyyy-MM-dd HH:mm:ss");
		}else{
			specifiedDate =  totalStartTime;
		}
		
		System.out.println( totalStartTime + " 开始导入文本详细数据........");
		long totalTimeTestStart = System.currentTimeMillis();// 记录总的开始时间
		long timeTestStart = System.currentTimeMillis();// 记录开始时间
		
		//导入日线数据
		importStockDailyData(df, timeTestStart);		
		//历史数据统计验证
		historyDataCountValidate(df, timeTestStart,specifiedDate);
		
		long totalTimeTestEnd = System.currentTimeMillis();// 记录总的结束时间
		long totalTime = totalTimeTestEnd - totalTimeTestStart ;
		long totalSecondTime = totalTime / 1000;
		System.out.println("从" + totalStartTime + "开始导入到" + df.format(new Date()) + "结束，总计消耗:" + totalSecondTime + "秒");
	}
	
	/**
	 * 导入股票日线数据
	 * @param df
	 * @param timeTestStart
	 * @throws IOException
	 */
	private static void importStockDailyData(SimpleDateFormat df, long timeTestStart) throws IOException {
		//第0步：清空两表数据
		DatabaseConnect.cleanStockData(conn);
		// 第一步：文本导入日线详细数据
		Files.walkFileTree(Paths.get("/Users/ruiyang/servers/data/in"), new FindTxTAVisitor());
		long timeTestEnd = System.currentTimeMillis();// 记录结束时间
		long time = timeTestEnd - timeTestStart;
		long secondTime = time / 1000;
		System.out.println(df.format(new Date()) + " 文本导入" + FindTxTAVisitor.stockNo+ "支股票" + (FindTxTAVisitor.id -10000000) + "条日线。小计消耗:" + secondTime + "秒");
		
		System.out.println(df.format(new Date()) + " 开始导入文本摘要数据........");
		timeTestStart = System.currentTimeMillis();// 记录开始时间
		// 第二步：文本导入日线概要数据
		Files.walkFileTree(Paths.get("/Users/ruiyang/servers/data/in"), new FindTxTBVisitor());
		DatabaseConnect.closeConnection(conn);
		timeTestEnd = System.currentTimeMillis();// 记录结束时间
		time = timeTestEnd - timeTestStart;
		secondTime = time / 1000;
		System.out.println(df.format(new Date()) + " 文本导入" + FindTxTBVisitor.stockNo+ "支股票。小计消耗:" + secondTime + "秒");
	}


	/**
	 * 历史数据统计验证
	 * @param df
	 * @param timeTestStart
	 * @param specifiedDate 
	 * @throws IOException
	 * @throws SQLException
	 */
	private static void historyDataCountValidate(SimpleDateFormat df, long timeTestStart, String specifiedDate) throws IOException, SQLException {
		
		//==========================================================================================================//
		
		System.out.println(df.format(new Date()) + " 开始更新历史最高最低价和交易日，目标价数据........");
		timeTestStart = System.currentTimeMillis();// 记录开始时间		
		conn = DatabaseConnect.getConnection();
		
		// 第三步：计算历史最高价，历史最低价及对应交易日，计算目标价
		stockHistoryCountValidate.updateMaxMinGoalPrice2StockStrategy(conn,specifiedDate);

		long timeTestEnd = System.currentTimeMillis();// 记录结束时间
		long time = timeTestEnd - timeTestStart;
		long secondTime = time / 1000;
		System.out.println(df.format(new Date()) + " 更新历史最高最低价和交易日，目标价 小计共消耗:" + secondTime + "秒"); //325秒
		
		System.out.println(df.format(new Date()) + " 开始更新目标交易日数据........");
		timeTestStart = System.currentTimeMillis();// 记录开始时间
		
		// 第四步：计算目标价交易日
		stockHistoryCountValidate.updateGoalDay2StockStrategy(conn,specifiedDate);
		
		DatabaseConnect.closeConnection(conn);
		timeTestEnd = System.currentTimeMillis();// 记录结束时间
		time = timeTestEnd - timeTestStart;
		secondTime = time / 1000;
		System.out.println(df.format(new Date()) + " 更新目标交易日共消耗:" + secondTime + "秒");	//26秒	
		
		//==========================================================================================================//			
		
		System.out.println(df.format(new Date()) + " 开始更新每支股票的目标交易日后30日内最高价及交易日，最低价及交易日,涨幅和跌幅数据........");
		timeTestStart = System.currentTimeMillis();// 记录开始时间
		conn = DatabaseConnect.getConnection();
		
		// 第五步：计算目标交易日后，30日内最高价及交易日，最低价及交易日，涨幅和跌幅
		stockHistoryCountValidate.updateGoalDayBack30MaxMinPrice2StockStrategy(conn,specifiedDate);
		
		DatabaseConnect.closeConnection(conn);
		timeTestEnd = System.currentTimeMillis();// 记录结束时间
		time = timeTestEnd - timeTestStart;
		secondTime = time / 1000;
		System.out.println(df.format(new Date()) + " 更新每支股票的目标交易日后30日内最高价及交易日，最低价及交易日,涨幅和跌幅数据 小计共消耗:" + secondTime + "秒"); //106秒		
		
	}

}
