package com.soulmate.data.imp;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UnsupportedEncodingException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

import cn.hutool.core.util.StrUtil;

public class StockDataImport {
	int bufferSize = 20 * 1024 * 1024;// 设读取文件的缓存为20MB
	private BufferedReader br = null;
	public static Map<String,String> stockCodeMap = new HashMap<String,String>();
	

	/**
	 * 导入日线股票文本数据到数据库stock表
	 * @param conn
	 * @param filename
	 * @param id
	 * @param specifiedDate 
	 * @return
	 * @throws SQLException
	 * @throws FileNotFoundException
	 * @throws UnsupportedEncodingException
	 */
	public long readDailyFile2DBStock(Connection conn, String filename, long id, String specifiedDate)
			throws SQLException, FileNotFoundException, UnsupportedEncodingException {
		File file = new File(filename);
		if (file.isFile() && file.exists()) {
			BufferedInputStream bis = new BufferedInputStream(new FileInputStream(file));
			InputStreamReader isr = new InputStreamReader(bis, "GBK");
			br = new BufferedReader(isr, bufferSize);
			int count = 1;// 计数器
			String lineTXT = null;
			PreparedStatement pstmt = null;
			String[] temp = null;
			conn.setAutoCommit(false);// 设置数据手动提交，自己管理事务
			String sql = "insert into soulmate_stock(id, name,code,day,openprice,highprice,lowprice,closeprice,tradevolume,tradeamount) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
			pstmt = conn.prepareStatement(sql);
			try {
				String code = "";
				String name = "";
				if ((lineTXT = br.readLine()) != null) {
					temp = lineTXT.split(" ");
					code = temp[0];
					name = temp[1];
				}
				if (br.readLine() != null) {
					while ((lineTXT = br.readLine()) != null) {
						if (lineTXT.startsWith("19")||lineTXT.startsWith("20")) {
							temp = lineTXT.split("	");
							String day = temp[0].replace("/", "-").concat(" 00:00:00");
							if(day.compareTo(specifiedDate) <= 0){
								pstmt.setLong(1, ++id);
								pstmt.setString(2, name);
								pstmt.setString(3, code);
								pstmt.setString(4, day);
								pstmt.setDouble(5, Double.parseDouble(temp[1]));
								pstmt.setDouble(6, Double.parseDouble(temp[2]));
								pstmt.setDouble(7, Double.parseDouble(temp[3]));
								pstmt.setDouble(8, Double.parseDouble(temp[4]));
								pstmt.setLong(9, Long.parseLong(temp[5]));
								pstmt.setDouble(10, Double.parseDouble(temp[6]));
								pstmt.addBatch();// 用PreparedStatement的批量处理
								if (count % 5000 == 0) {// 当增加了500个批处理的时候再提交
									pstmt.executeBatch();// 执行批处理
									conn.commit();
									pstmt.clearBatch();
									// 打印插入的条数
//									 System.out.println("count: " + count);
								}
								count++;
							}else{
								break;
							}
						}
					}
				}

				pstmt.executeBatch();// 执行批处理
				conn.commit();
				pstmt.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		return id;
	}
	
	/**
	 * 导入周线股票文本数据到数据库stock表
	 * @param conn
	 * @param filename
	 * @param id
	 * @param specifiedDate 
	 * @return
	 * @throws SQLException
	 * @throws FileNotFoundException
	 * @throws UnsupportedEncodingException
	 */
	public long readWeeklyFile2DBStock(Connection conn, String filename, long id, String specifiedDate)
			throws SQLException, FileNotFoundException, UnsupportedEncodingException {
		File file = new File(filename);
		if (file.isFile() && file.exists()) {
			BufferedInputStream bis = new BufferedInputStream(new FileInputStream(file));
			InputStreamReader isr = new InputStreamReader(bis, "GBK");
			br = new BufferedReader(isr, bufferSize);
			int count = 1;// 计数器
			String lineTXT = null;
			PreparedStatement pstmt = null;
			String[] temp = null;
			conn.setAutoCommit(false);// 设置数据手动提交，自己管理事务
			String sql = "insert into soulmate_stock(id, name,code,day,openprice,highprice,lowprice,closeprice,tradevolume,macddif,macddea,macdmacd) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
			pstmt = conn.prepareStatement(sql);
			try {
				String code = "";
				String name = "";
				if ((lineTXT = br.readLine()) != null) {
					lineTXT = StrUtil.removeAll(lineTXT, " ");
					code = StrUtil.sub(lineTXT,-1,-7);
					name = StrUtil.sub(lineTXT,-8,0);
				}
				if (br.readLine() != null) {
					while ((lineTXT = br.readLine()) != null) {
						lineTXT = StrUtil.trimToEmpty(lineTXT);
						if (lineTXT.startsWith("19")||lineTXT.startsWith("20")) {
							temp = lineTXT.split("	");
							String day = StrUtil.trimToEmpty(temp[0]).replace("/", "-").concat(" 00:00:00");
							if(day.compareTo(specifiedDate) <= 0){
								pstmt.setLong(1, ++id);
								pstmt.setString(2, name);
								pstmt.setString(3, code);
								pstmt.setString(4, day);
								pstmt.setDouble(5, Double.parseDouble(StrUtil.trimToEmpty(temp[1])));
								pstmt.setDouble(6, Double.parseDouble(StrUtil.trimToEmpty(temp[2])));
								pstmt.setDouble(7, Double.parseDouble(StrUtil.trimToEmpty(temp[3])));
								pstmt.setDouble(8, Double.parseDouble(StrUtil.trimToEmpty(temp[4])));
								pstmt.setLong(9, Long.parseLong(StrUtil.trimToEmpty(temp[5])));
								pstmt.setDouble(10, Double.parseDouble(StrUtil.isEmpty(StrUtil.trimToEmpty(temp[19])) ?  "0" : StrUtil.trimToEmpty(temp[19])));
								pstmt.setDouble(11, Double.parseDouble(StrUtil.isEmpty(StrUtil.trimToEmpty(temp[20])) ?  "0" : StrUtil.trimToEmpty(temp[20])));
								pstmt.setDouble(12, Double.parseDouble(StrUtil.isEmpty(StrUtil.trimToEmpty(temp[21])) ?  "0" : StrUtil.trimToEmpty(temp[21])));
								stockCodeMap.put(code, name);
								pstmt.addBatch();// 用PreparedStatement的批量处理
								if (count % 5000 == 0) {// 当增加了500个批处理的时候再提交
									pstmt.executeBatch();// 执行批处理
									conn.commit();
									pstmt.clearBatch();
									// 打印插入的条数
//									 System.out.println("count: " + count);
								}
								count++;
							}else{
								break;
							}
						}
					}
				}

				pstmt.executeBatch();// 执行批处理
				conn.commit();
				pstmt.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		return id;
	}
	


	/**
	 * 导入股票文本数据到数据库stock_strategy表
	 * @param conn
	 * @param filename
	 * @param id
	 * @return
	 * @throws SQLException
	 * @throws FileNotFoundException
	 * @throws UnsupportedEncodingException
	 */
	public long readDailyFile2DBStockStrategy(Connection conn, String filename, long id)
			throws SQLException, FileNotFoundException, UnsupportedEncodingException {
		File file = new File(filename);
		if (file.isFile() && file.exists()) {
			BufferedInputStream bis = new BufferedInputStream(new FileInputStream(file));
			InputStreamReader isr = new InputStreamReader(bis, "GBK");
			br = new BufferedReader(isr, bufferSize);
			String lineTXT = null;
			PreparedStatement pstmt = null;
			String[] temp = null;
			conn.setAutoCommit(false);// 设置数据手动提交，自己管理事务
			String sql = "insert into soulmate_stock_strategy(id, name,code) values (?, ?, ?)";
			pstmt = conn.prepareStatement(sql);
			try {
				String code = "";
				String name = "";
				if ((lineTXT = br.readLine()) != null) {
					temp = lineTXT.split(" ");
					code = temp[0];
					name = temp[1];
				}
				if ((lineTXT = br.readLine()) != null)
					;
				if ((lineTXT = br.readLine()) != null) {
					if (lineTXT.startsWith("19")||lineTXT.startsWith("20")) {
						pstmt.setLong(1, ++id);
						pstmt.setString(2, name);
						pstmt.setString(3, code);
						pstmt.execute();
						conn.commit();
						pstmt.close();
					}
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		return id;
	}

}
