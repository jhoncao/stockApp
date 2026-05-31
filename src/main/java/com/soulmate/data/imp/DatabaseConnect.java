package com.soulmate.data.imp;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseConnect {
	int bufferSize = 20 * 1024 * 1024;// 设读取文件的缓存为20MB

	String driver = "com.mysql.jdbc.Driver";
	static String dbName = "stock";
	static String password = System.getenv().getOrDefault("DB_PASSWORD", "");
	static String userName = "root";
	static String url = "jdbc:mysql://127.0.0.1:3306/" + dbName
			+ "?rewriteBatchedStatements=true&useUnicode=true&characterEncoding=UTF-8";
	static String sql = "select * from stock";
	static Connection conn = null;
	
	/**
	 * 清空两表数据
	 * @param conn
	 * @throws SQLException
	 */
	public static void cleanStockData(Connection conn){
		Statement stmt;
		try {
			stmt = conn.createStatement();
			String cleanStockStrategySql = "TRUNCATE soulmate_stock_strategy";
			String cleanStockSql = "TRUNCATE soulmate_stock";
			stmt.addBatch(cleanStockStrategySql); //26秒
			stmt.addBatch(cleanStockSql);
			stmt.executeBatch();
			stmt.close();
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}
	
	/**
	 * 按日期删除日线表数据
	 * @param conn
	 * @throws SQLException
	 */
	public static void cleanStockDataBySpecifiedDate (Connection conn,String specifiedDate){
		Statement stmt;
		try {
			conn.setAutoCommit(false);// 设置数据手动提交，自己管理事务
			stmt = conn.createStatement();
			String cleanStockSqlBySpecifiedDate = "delete from soulmate_stock where day > '" + specifiedDate +"'";
			stmt.execute(cleanStockSqlBySpecifiedDate);
			conn.commit();
			stmt.close();
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}


	public static Connection getConnection() {
		try {
			if (null == conn || (null!=conn && conn.isClosed())) {
				try {
					Class.forName("com.mysql.jdbc.Driver");
				} catch (ClassNotFoundException e) {
					e.printStackTrace();
				}
				try {
					conn = DriverManager.getConnection(url, userName, password);
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}

		return conn;
	}

	public static void closeConnection(Connection conn) {
		try {
			conn.close();
			conn = null;
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}

}
