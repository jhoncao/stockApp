/**
*@Project Name：stockapp
*@Package Name：com.soulmate.data.imp
*@File Name： StockDailyCount.java
*@Date：2018年2月19日-上午11:12:18
*@Copyright (c)2018 soulmate Inc. All rights reserved.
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
import java.util.Map;
import java.util.Scanner;

import com.soulmate.util.DateUtils;

/**
 * @Class Name：StockCount
 * @Class Description：<br />
 * @Creator：caojianmiao @Modifier：
 * @Modify Date：2018年2月19日-上午11:12:18 @Description：
 */

public class StockWeeklyCount {
	private static StockDataImport stockDataImport = new StockDataImport();
	private static Connection conn = DatabaseConnect.getConnection();
	private static StockWeeklyCountTools stockWeeklyCountTools = new StockWeeklyCountTools();
	private static Scanner scanner = null;
	private static String specifiedDate = "";


	private static class FindTxTAVisitor extends SimpleFileVisitor<Path> {
		private static long id = 10000000;
		private static long stockNo = 0;

		@Override
		/**
		 * 导入故事20000年1月1日到2017年12月1日，3447支股票739万8287条周线数据到stock表， 本机约需395秒7分钟左右
		 */
		public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
			try {

				id = stockDataImport.readWeeklyFile2DBStock(conn, file.toString(), id, specifiedDate);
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
		
		//导入周线数据
		importStockWeeklyData(df, timeTestStart);		
		//历史数据统计验证
		weeklyDataCountValidate(df, timeTestStart,specifiedDate,StockDataImport.stockCodeMap);
		
		long totalTimeTestEnd = System.currentTimeMillis();// 记录总的结束时间
		long totalTime = totalTimeTestEnd - totalTimeTestStart ;
		long totalSecondTime = totalTime / 1000;
		System.out.println("从" + totalStartTime + "开始导入到" + df.format(new Date()) + "结束，总计消耗:" + totalSecondTime + "秒");
	}
	
	/**
	 * 导入股票周线数据
	 * @param df
	 * @param timeTestStart
	 * @throws IOException
	 */
	private static void importStockWeeklyData(SimpleDateFormat df, long timeTestStart) throws IOException {
		//第0步：清空两表数据
		DatabaseConnect.cleanStockData(conn);
		// 第一步：文本导入周线详细数据
		Files.walkFileTree(Paths.get("/Users/ruiyang/servers/data/in"), new FindTxTAVisitor());
		long timeTestEnd = System.currentTimeMillis();// 记录结束时间
		long time = timeTestEnd - timeTestStart;
		long secondTime = time / 1000;
		System.out.println(df.format(new Date()) + " 文本导入" + FindTxTAVisitor.stockNo+ "支股票" + (FindTxTAVisitor.id -10000000) + "条周线。小计消耗:" + secondTime + "秒");
//		System.out.println(stockDataImport.stockCodeMap);
		System.out.println(df.format(new Date()) + " 开始导入文本摘要数据........");
		timeTestStart = System.currentTimeMillis();// 记录开始时间
	}


	/**
	 * 周线历史数据统计验证
	 * @param df
	 * @param timeTestStart
	 * @param specifiedDate 
	 * @throws IOException
	 * @throws SQLException
	 */
	private static void weeklyDataCountValidate(SimpleDateFormat df, long timeTestStart, String specifiedDate, Map<String,String> stockCodeMap) throws IOException, SQLException {
		
		//==========================================================================================================//
		
		System.out.println(df.format(new Date()) + " 开始按dif和macd处理周线数据........");
		timeTestStart = System.currentTimeMillis();// 记录开始时间		
		conn = DatabaseConnect.getConnection();
		
		// 循环List按DIF和MACD指标逐个处理周线数据
		stockWeeklyCountTools.getMacdDifStockList(conn,specifiedDate,stockCodeMap);

		DatabaseConnect.closeConnection(conn);
		long timeTestEnd = System.currentTimeMillis();// 记录结束时间
		long time = timeTestEnd - timeTestStart;
		long secondTime = time / 1000;
		System.out.println(df.format(new Date()) + " 处理周线数据共消耗:" + secondTime + "秒"); //21秒
		
	}

}
