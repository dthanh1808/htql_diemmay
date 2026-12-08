package connect;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;

public class ConnectDB {
    private static ConnectDB instance;
    private static final AtomicBoolean LOGGED_CONNECTED = new AtomicBoolean(false);

    private ConnectDB() {
    }

    public static ConnectDB getInstance() {
        if (instance == null) {
            instance = new ConnectDB();
        }
        return instance;
    }

    /**
     * Luôn mở một kết nối mới cho mỗi thao tác / transaction.
     * Bên gọi BẮT BUỘC dùng try-with-resources để tự đóng kết nối sau khi xong.
     */
    public static Connection getConnection() {
        try {
            return openConnection();
        } catch (SQLException e) {
            throw new IllegalStateException("Không kết nối được SQL Server: " + e.getMessage(), e);
        }
    }

    /** Mỗi transaction có kết nối riêng. */
    public static Connection openConnection() throws SQLException {
        Properties settings = new Properties();
        Path file = Path.of(System.getProperty("giathanh.db.config", "config/database.properties"));
        if (Files.exists(file)) {
            try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                settings.load(reader);
            } catch (IOException e) {
                throw new SQLException("Không đọc được cấu hình " + file, e);
            }
        }
        String url = config("giathanh.db.url", "GIATHANH_DB_URL",
                settings.getProperty("db.url",
                        "jdbc:sqlserver://localhost:1433;databaseName=QuanLyBanHang;encrypt=true;trustServerCertificate=true;loginTimeout=5;socketTimeout=15000;"));
        Properties properties = new Properties();
        properties.setProperty("loginTimeout", "5");
        properties.setProperty("socketTimeout", "15000");
        if (!url.toLowerCase(Locale.ROOT).contains("integratedsecurity=true")) {
            properties.setProperty("user", config("giathanh.db.user", "GIATHANH_DB_USER",
                    settings.getProperty("db.user", "sa")));
            properties.setProperty("password", config("giathanh.db.password", "GIATHANH_DB_PASSWORD",
                    settings.getProperty("db.password", "123456")));
        }
        Connection conn = DriverManager.getConnection(url, properties);
        if (LOGGED_CONNECTED.compareAndSet(false, true)) {
            System.out.println("Connected!");
        }
        return conn;
    }

    private static String config(String key, String env, String fallback) {
        String property = System.getProperty(key);
        if (property != null) return property;
        String value = System.getenv(env);
        return value == null ? fallback : value;
    }
}
