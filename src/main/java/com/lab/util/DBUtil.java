package com.lab.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Properties;

/**
 * JDBC 数据库连接工具类（公共底座）
 * <p>
 * 职责：
 * 1. 启动时从 classpath 读取 db.properties 配置并加载 MySQL 驱动；
 * 2. 统一提供获取数据库连接的方法；
 * 3. 统一提供关闭 JDBC 资源及事务回滚的辅助方法，避免各 DAO/Service 重复写样板代码。
 */
public class DBUtil {

    private static final String DRIVER;
    private static final String URL;
    private static final String USERNAME;
    private static final String PASSWORD;

    // 静态代码块：类首次加载时读取一次配置文件并注册 JDBC 驱动
    static {
        Properties props = new Properties();
        try (InputStream is = DBUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (is == null) {
                throw new RuntimeException("未找到 db.properties，请将 db.properties.example 复制为 db.properties 并配置本地数据库密码！");
            }
            props.load(is);

            DRIVER = getRequiredProperty(props, "db.driver");
            URL = getRequiredProperty(props, "db.url");
            USERNAME = getRequiredProperty(props, "db.username");
            PASSWORD = getRequiredProperty(props, "db.password");

            // 加载 MySQL JDBC 驱动类
            Class.forName(DRIVER);
        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException("初始化数据库连接配置失败：" + e.getMessage(), e);
        }
    }

    /**
     * 读取必填配置项并去除首尾空格，防止手改 db.properties 时误留空格导致连接失败
     */
    private static String getRequiredProperty(Properties props, String key) {
        String value = props.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            throw new RuntimeException("db.properties 缺少必要配置项：" + key);
        }
        return value.trim();
    }

    /**
     * 获取一个新的数据库连接
     *
     * @return MySQL Connection 对象
     * @throws SQLException 连接失败时抛出异常
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USERNAME, PASSWORD);
    }

    /**
     * 释放查询操作使用的 JDBC 资源（按 ResultSet -> PreparedStatement -> Connection 顺序关闭）
     *
     * @param rs   结果集（可为 null）
     * @param ps   预编译语句对象（可为 null）
     * @param conn 数据库连接（可为 null；若处于外部事务中请传 null，由 Service 统一关闭）
     */
    public static void close(ResultSet rs, PreparedStatement ps, Connection conn) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException ignored) {
            }
        }
        if (ps != null) {
            try {
                ps.close();
            } catch (SQLException ignored) {
            }
        }
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }

    /**
     * 释放增删改操作使用的 JDBC 资源（重载方法，无 ResultSet）
     *
     * @param ps   预编译语句对象（可为 null）
     * @param conn 数据库连接（可为 null）
     */
    public static void close(PreparedStatement ps, Connection conn) {
        close(null, ps, conn);
    }

    /**
     * 安全回滚事务（供 Service 层 catch 块调用，避免回滚时再次抛出受检异常）
     *
     * @param conn 开启了手动事务的连接对象
     */
    public static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
        }
    }

    /**
     * 恢复自动提交并关闭连接（供 Service 层事务结束的 finally 块调用）
     *
     * @param conn 开启了手动事务的连接对象
     */
    public static void closeTransactionConn(Connection conn) {
        if (conn != null) {
            try {
                // 习惯性恢复自动提交，再关闭连接
                conn.setAutoCommit(true);
            } catch (SQLException ignored) {
            }
            try {
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }
}
