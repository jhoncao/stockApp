package com.soulmate.data.imp;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import cn.hutool.poi.excel.ExcelUtil;
import cn.hutool.poi.excel.ExcelWriter;

public class StockWeeklyCountTools {
	int bufferSize = 20 * 1024 * 1024;// 设读取文件的缓存为20MB

	
	/**
	 * 循环List按DIF和MACD指标逐个处理周线数据
	 * @param conn
	 * @param specifiedDate 
	 * @param stockCodeMap
	 * @throws SQLException
	 */
	public void getMacdDifStockList(Connection conn, String specifiedDate, Map<String,String> stockCodeMap) throws SQLException {
		Iterator<String> stockIterator = stockCodeMap.keySet().iterator();
		PreparedStatement pstmt= null;
		ResultSet rst = null;
		List<Map<String,String>> goalStockList = new ArrayList<Map<String,String>>();
		while (stockIterator.hasNext()){
			String stockCode = (String) stockIterator.next();
			conn.setAutoCommit(false);// 设置数据手动提交，自己管理事务
			String getStockWeeklyDataSql = "SELECT * FROM soulmate_stock WHERE CODE = ?";
			pstmt = conn.prepareStatement(getStockWeeklyDataSql);
			pstmt.setString(1, stockCode);
			rst = pstmt.executeQuery();
			if(rst.next()){
				double macddif = rst.getBigDecimal("macddif").doubleValue();
				macdDifStockProcess(rst,macddif,goalStockList);
			}
		}
		

		if(rst != null){
			rst.close();
			rst = null;
		}
		
		if(pstmt != null){
			pstmt.close();
			pstmt = null;
		}
		
        //通过工具类创建writer  
        String path = "D:/stockWeeklyCount.xlsx";  
        ExcelWriter writer = ExcelUtil.getWriter(path);  
        File file = new File(path);  
        if(file.exists()) {  
            file.delete();  
        }
        //跳过当前行，即第一行，非必须，在此演示用  
        writer.passCurrentRow();  
        writer.writeCellValue(0,0,"代码");
        writer.writeCellValue(1,0,"名称");
        writer.writeCellValue(2,0,"DIF-+日");
        writer.writeCellValue(3,0,"DIF-+值");
        writer.writeCellValue(4,0,"MACD-+值");
        writer.writeCellValue(5,0,"最大DIF值");
        writer.writeCellValue(6,0,"最大DIF日");
        writer.writeCellValue(7,0,"最大MACD值");
        writer.writeCellValue(8,0,"最大MACD日");
        writer.writeCellValue(9,0,"M+-日");
        writer.writeCellValue(10,0,"M+-DIF值");
        writer.writeCellValue(11,0,"M+-MACD值");
        writer.writeCellValue(12,0,"D_M都大日");
        writer.writeCellValue(13,0,"DIF大值");
        writer.writeCellValue(14,0,"MACD大值");
        writer.writeCellValue(15,0,"收盘价");
        writer.writeCellValue(16,0,"收盘第二日");
        writer.writeCellValue(17,0,"第二日最高价");
        writer.writeCellValue(18,0,"第二日最低价");
        writer.writeCellValue(19,0,"涨幅");
        writer.writeCellValue(20,0,"跌幅");
  
        for(int i=0; i<goalStockList.size(); i++){
        	Map<String,String> stockMap = goalStockList.get(i);
        	writer.writeRows(stockMap,false);
        }
        writer.close();  		
		
	}


	/**
	 * 第1步：DIF由负转正，且MACD为正值
	 * 读入第1条周线，存入DIF值，如果>=0，不处理继续下1条。如果<0，再读1条，如果该条<0，继续再读1条
	 * 直到该条DIF>0且MACD>0，缓存dn2pDay日期，dn2pDif值，dn2pMacd值，dn2pMp2n1HighPrice最高价，dn2pMp2n1HighPriceDay最高价日
	 * @param rst
	 * @param macddif
	 * @throws SQLException
	 */
	private void macdDifStockProcess(ResultSet rst, double macddif, List<Map<String,String>> goalStockList) throws SQLException {
		Map<String,String> difMacdMap = new LinkedHashMap<String,String>();
		while(rst.next()){
			double macddif1 = rst.getBigDecimal("macddif").doubleValue();
			double macdmacd1 = rst.getBigDecimal("macdmacd").doubleValue();
			if(macddif <= 0 && macddif1 > 0 && macdmacd1 > 0){
				String day = rst.getString("day").substring(0, 10);
				difMacdMap.put("code", rst.getString("code"));
				difMacdMap.put("name", rst.getString("name"));
				difMacdMap.put("dn2pDay", day);
				difMacdMap.put("dn2pDif", String.valueOf(macddif1));
				difMacdMap.put("dn2pMacd", String.valueOf(macdmacd1));
				double dn2pMp2n1MaxDif = macddif1;
				double dn2pMp2n1MaxMacd = macdmacd1;
				difMacdMap.put("dn2pMp2n1MaxDif", String.valueOf(dn2pMp2n1MaxDif));
				difMacdMap.put("dn2pMp2n1MaxDifDay", day);
				difMacdMap.put("dn2pMp2n1MaxMacd", String.valueOf(dn2pMp2n1MaxMacd));
				difMacdMap.put("dn2pMp2n1MaxMacdDay", day);
				getDMp2n1DifMacd(rst, goalStockList, difMacdMap, dn2pMp2n1MaxDif,dn2pMp2n1MaxMacd);
			}else{
				macddif = macddif1;	
			}
		}
	}

	/**
	 * 第2步 DIF为正值，MACD由正转负，找到DIF由负转正日，到MACD正转负日期间的最高价
	 * 读入1条周线，如果DIF<=0，清除缓存Map，进入循环1。
	 * 否则检查MACD是否>=0，如果是继续循环，比较并缓存DIF和MACD最大值及日期
	 * 直到MACD<0，缓存dMp2n1Day日期，dMp2n1Dif值，dMp2n1Macd值
	 * @param rst
	 * @param goalStockList
	 * @param difMacdMap
	 * @param dn2pMp2n1HighPrice
	 * @throws SQLException
	 */
	private void getDMp2n1DifMacd(ResultSet rst, List<Map<String, String>> goalStockList,
			Map<String, String> difMacdMap, double dn2pMp2n1MaxDif, double dn2pMp2n1MaxMacd) throws SQLException {
		while(rst.next()){
			double macddif1 = rst.getBigDecimal("macddif").doubleValue();
			double macdmacd1 = rst.getBigDecimal("macdmacd").doubleValue();
			String currDay = rst.getString("day").substring(0, 10);
			if(macddif1 > 0 && macdmacd1 >= 0){
				if (dn2pMp2n1MaxDif <= macddif1) {
					difMacdMap.put("dn2pMp2n1MaxDif", String.valueOf(macddif1));
					difMacdMap.put("dn2pMp2n1MaxDifDay", currDay);
					dn2pMp2n1MaxDif = macddif1;
				}
				if (dn2pMp2n1MaxMacd <= macdmacd1) {
					difMacdMap.put("dn2pMp2n1MaxMacd", String.valueOf(macdmacd1));
					difMacdMap.put("dn2pMp2n1MaxMacdDay", currDay);
					dn2pMp2n1MaxMacd = macdmacd1;
				}				
			} else if(macddif1 > 0 && macdmacd1 < 0) {
				if (dn2pMp2n1MaxDif <= macddif1) {
					difMacdMap.put("dn2pMp2n1MaxDif", String.valueOf(macddif1));
					difMacdMap.put("dn2pMp2n1MaxDifDay", currDay);
					dn2pMp2n1MaxDif = macddif1;
				}
				if (dn2pMp2n1MaxMacd <= macdmacd1) {
					difMacdMap.put("dn2pMp2n1MaxMacd", String.valueOf(macdmacd1));
					difMacdMap.put("dn2pMp2n1MaxMacdDay", currDay);
					dn2pMp2n1MaxMacd = macdmacd1;
				}				
				difMacdMap.put("dMp2n1Day", currDay);
				difMacdMap.put("dMp2n1Dif", String.valueOf(macddif1));
				difMacdMap.put("dMp2n1Macd", String.valueOf(macdmacd1));
				getDMn2p1DifMacd(rst, goalStockList, difMacdMap, dn2pMp2n1MaxDif,dn2pMp2n1MaxMacd);
			} else {
				macdDifStockProcess(rst,macddif1,goalStockList);
			}
		}
	}

	/**
	 * 第3步：DIF>0，MACD由负转正。找MACD和DIF均大于前面最大值的那一周收盘价，取下周最高价和最低价计算涨跌幅
	 * 读入1条周线，如果DIF<=0，清除缓存Map，进入循环1。
	 * >则缓存dMn2p1DifDay日，dMn2p1Dif值，dMn2p1Macd值，dMn2p1HighPrice最高价，dMn2p1ClosePrice收盘价
	 * @param rst
	 * @param goalStockList
	 * @param difMacdMap
	 * @param dn2pMp2n1HighPrice
	 * @return
	 * @throws SQLException
	 */
	private void getDMn2p1DifMacd(ResultSet rst, List<Map<String, String>> goalStockList,
			Map<String, String> difMacdMap, double dn2pMp2n1MaxDif, double dn2pMp2n1MaxMacd) throws SQLException {
		while(rst.next()){
			double macddif1 = rst.getBigDecimal("macddif").doubleValue();
			double macdmacd1 = rst.getBigDecimal("macdmacd").doubleValue();
			String currDay = rst.getString("day").substring(0, 10);
			if(macddif1 > 0){
				if(macddif1 > dn2pMp2n1MaxDif && macdmacd1 > dn2pMp2n1MaxMacd) {
					difMacdMap.put("dMn2p1DifDay", currDay);
					difMacdMap.put("dMn2p1Dif", String.valueOf(macddif1));
					difMacdMap.put("dMn2p1Macd", String.valueOf(macdmacd1));
					difMacdMap.put("dMn2p1ClosePrice", String.valueOf(rst.getBigDecimal("closeprice").doubleValue()));
					if(rst.next()){
						double highprice = rst.getBigDecimal("highprice").doubleValue();
						double lowprice = rst.getBigDecimal("lowprice").doubleValue();
						currDay = rst.getString("day").substring(0, 10);
						
						difMacdMap.put("dMn2p1DifDay_1", currDay);
						difMacdMap.put("dMn2p1DifHighPrice", String.valueOf(highprice));
						difMacdMap.put("dMn2p1DifLowPrice", String.valueOf(lowprice));

						double dMn2p1ClosePrice = Double.parseDouble(difMacdMap.get("dMn2p1ClosePrice"));
						DecimalFormat  df = new DecimalFormat("######0.00");   
						
						difMacdMap.put("upRate",String.valueOf(df.format((highprice-dMn2p1ClosePrice)/dMn2p1ClosePrice*100)));
						difMacdMap.put("downRate",String.valueOf(df.format((lowprice-dMn2p1ClosePrice)/dMn2p1ClosePrice*100)));
						
						goalStockList.add(difMacdMap);
						macdDifStockProcess(rst,macddif1,goalStockList);
					}
				}
			} else {
				macdDifStockProcess(rst,macddif1,goalStockList);
			}
		}
	}
}
