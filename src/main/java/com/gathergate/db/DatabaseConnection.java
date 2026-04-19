package com.gathergate.db;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Database connection pool manager using HikariCP
 */
public class DatabaseConnection {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseConnection.class);
    private static final String CONFIG_FILE_NAME = "gathergate.properties";

    private static final Path LOCAL_MYSQL_DIR = Paths.get(".local-mysql");
    private static final Path LOCAL_MYSQL_DATA_DIR = LOCAL_MYSQL_DIR.resolve("data");
    private static final Path LOCAL_MYSQL_LOG_FILE = LOCAL_MYSQL_DIR.resolve("mysqld.err");
    private static final Path LOCAL_MYSQL_PID_FILE = LOCAL_MYSQL_DATA_DIR.resolve("Asrock.pid");
    private static final String LOCAL_MYSQL_HOST = "127.0.0.1";
    private static final int LOCAL_MYSQL_PORT = 3307;

    private static final String DEFAULT_DB_DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final String DEFAULT_DB_URL = buildDefaultJdbcUrl();
    private static final String DEFAULT_DB_USER = "root";
    private static final String DEFAULT_DB_PASSWORD = "";

    private static final int DEFAULT_MAX_POOL_SIZE = 5;
    private static final int DEFAULT_MIN_IDLE = 1;

    private static HikariDataSource dataSource;
    private static volatile Process localMySqlProcess;
    private static final Object LOCAL_MYSQL_LOCK = new Object();

    static {
        initializeDataSource();
    }

    /**
     * Initialize the connection pool
     */
    private static void initializeDataSource() {
        DbConfig dbConfig = loadDbConfig();
        try {
            maybeStartLocalMySql(dbConfig);

            HikariConfig config = new HikariConfig();
            config.setDriverClassName(dbConfig.driverClassName);
            String jdbcUrl = normalizeJdbcUrl(dbConfig.jdbcUrl);
            config.setJdbcUrl(jdbcUrl);
            config.setUsername(dbConfig.username);
            config.setPassword(dbConfig.password);
            config.setMaximumPoolSize(dbConfig.maxPoolSize);
            config.setMinimumIdle(dbConfig.minIdle);
            config.setConnectionTimeout(30000);
            config.setIdleTimeout(600000);
            config.setMaxLifetime(1800000);
            config.setAutoCommit(true);

            dataSource = new HikariDataSource(config);
            logger.info("Database connection pool initialized ({})", sanitizeJdbcUrl(jdbcUrl));
        } catch (Exception e) {
            logger.error("Failed to initialize database connection pool: {}", e.getMessage(), e);
            // Do not throw RuntimeException here to avoid ExceptionInInitializerError
            dataSource = null;
        }
    }

    private static DbConfig loadDbConfig() {
        Properties props = loadPropertiesFromDisk();

        String driverClassName = firstNonBlank(
                System.getProperty("gathergate.db.driver"),
                System.getenv("GATHERGATE_DB_DRIVER"),
                props.getProperty("db.driver"),
                DEFAULT_DB_DRIVER);

        String jdbcUrl = firstNonBlank(
                System.getProperty("gathergate.db.url"),
                System.getenv("GATHERGATE_DB_URL"),
                props.getProperty("db.url"),
                DEFAULT_DB_URL);

        String username = firstNonBlank(
                System.getProperty("gathergate.db.user"),
                System.getenv("GATHERGATE_DB_USER"),
                props.getProperty("db.user"),
                DEFAULT_DB_USER);

        String password = firstNonNull(
                System.getProperty("gathergate.db.password"),
                System.getenv("GATHERGATE_DB_PASSWORD"),
                props.getProperty("db.password"),
                DEFAULT_DB_PASSWORD);

        int maxPoolSize = parseInt(firstNonBlank(
                System.getProperty("gathergate.db.pool.maxSize"),
                System.getenv("GATHERGATE_DB_POOL_MAX_SIZE"),
                props.getProperty("db.pool.maxSize"),
                String.valueOf(DEFAULT_MAX_POOL_SIZE)), DEFAULT_MAX_POOL_SIZE);

        int minIdle = parseInt(firstNonBlank(
                System.getProperty("gathergate.db.pool.minIdle"),
                System.getenv("GATHERGATE_DB_POOL_MIN_IDLE"),
                props.getProperty("db.pool.minIdle"),
                String.valueOf(DEFAULT_MIN_IDLE)), DEFAULT_MIN_IDLE);

        return new DbConfig(driverClassName, jdbcUrl, username, password, maxPoolSize, minIdle);
    }

    private static String buildDefaultJdbcUrl() {
        if (Files.isDirectory(LOCAL_MYSQL_DATA_DIR)) {
            return "jdbc:mysql://" + LOCAL_MYSQL_HOST + ":" + LOCAL_MYSQL_PORT
                    + "/gathergate?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        }
        return "jdbc:mysql://localhost:3306/gathergate?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    }

    private static String normalizeJdbcUrl(String jdbcUrl) {
        if (jdbcUrl == null) {
            return null;
        }

        // If the user is targeting the bundled local DB, prefer IPv4 loopback to avoid IPv6-only localhost issues.
        String localPrefix = "jdbc:mysql://localhost:" + LOCAL_MYSQL_PORT + "/";
        if (jdbcUrl.startsWith(localPrefix)) {
            return "jdbc:mysql://" + LOCAL_MYSQL_HOST + ":" + LOCAL_MYSQL_PORT + "/" + jdbcUrl.substring(localPrefix.length());
        }

        return jdbcUrl;
    }

    private static void maybeStartLocalMySql(DbConfig dbConfig) {
        if (dbConfig == null) {
            return;
        }

        if (!Files.isDirectory(LOCAL_MYSQL_DATA_DIR)) {
            return;
        }

        if (!isLocalMySqlAutostartEnabled()) {
            return;
        }

        JdbcTarget target = JdbcTarget.tryParseMySql(dbConfig.jdbcUrl);
        if (target == null) {
            return;
        }

        if (target.port != LOCAL_MYSQL_PORT) {
            return;
        }

        if (!isLoopbackHost(target.host)) {
            return;
        }

        if (isTcpPortOpen(LOCAL_MYSQL_HOST, LOCAL_MYSQL_PORT, 200)) {
            return; // already running
        }

        synchronized (LOCAL_MYSQL_LOCK) {
            if (isTcpPortOpen(LOCAL_MYSQL_HOST, LOCAL_MYSQL_PORT, 200)) {
                return;
            }
            if (localMySqlProcess != null && localMySqlProcess.isAlive()) {
                return;
            }

            Path mysqldExe = findMysqldExecutable();
            if (mysqldExe == null) {
                logger.warn("Local MySQL data dir exists ({}), but mysqld.exe was not found. Start MySQL manually or set GATHERGATE_MYSQLD_PATH / -Dgathergate.mysqld.path.",
                        LOCAL_MYSQL_DATA_DIR.toAbsolutePath());
                return;
            }

            try {
                startLocalMySql(mysqldExe);
            } catch (Exception e) {
                logger.warn("Failed to auto-start local MySQL: {}", e.getMessage(), e);
            }
        }
    }

    private static boolean isLocalMySqlAutostartEnabled() {
        String sys = System.getProperty("gathergate.localmysql.autostart");
        if (sys != null) {
            return Boolean.parseBoolean(sys.trim());
        }
        String env = System.getenv("GATHERGATE_LOCAL_MYSQL_AUTOSTART");
        if (env != null) {
            return Boolean.parseBoolean(env.trim());
        }
        return true;
    }

    private static boolean isLoopbackHost(String host) {
        if (host == null) {
            return false;
        }
        String normalized = host.trim().toLowerCase();
        return normalized.equals("localhost") || normalized.equals("127.0.0.1") || normalized.equals("::1");
    }

    private static boolean isTcpPortOpen(String host, int port, int timeoutMs) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static void startLocalMySql(Path mysqldExe) throws IOException, InterruptedException {
        Path basedir = mysqldExe.getParent() == null ? null : mysqldExe.getParent().getParent();
        if (basedir == null || !Files.isDirectory(basedir)) {
            throw new IOException("Invalid MySQL basedir for mysqld: " + mysqldExe);
        }

        // Clean up stale pid file if present (common after unclean shutdown)
        Files.deleteIfExists(LOCAL_MYSQL_PID_FILE);

        List<String> cmd = new ArrayList<>();
        cmd.add(mysqldExe.toString());
        cmd.add("--basedir=" + basedir.toString());
        cmd.add("--datadir=" + LOCAL_MYSQL_DATA_DIR.toAbsolutePath());
        cmd.add("--port=" + LOCAL_MYSQL_PORT);
        cmd.add("--bind-address=" + LOCAL_MYSQL_HOST);
        cmd.add("--log-error=" + LOCAL_MYSQL_LOG_FILE.toAbsolutePath());
        cmd.add("--pid-file=" + LOCAL_MYSQL_PID_FILE.toAbsolutePath());

        ProcessBuilder pb = new ProcessBuilder(cmd);
        if (Files.isDirectory(LOCAL_MYSQL_DIR)) {
            pb.directory(LOCAL_MYSQL_DIR.toAbsolutePath().toFile());
        }
        pb.redirectErrorStream(true);
        Path outLog = LOCAL_MYSQL_DIR.resolve("mysqld.out");
        try {
            Files.createDirectories(LOCAL_MYSQL_DIR);
        } catch (Exception ignored) {
        }
        pb.redirectOutput(ProcessBuilder.Redirect.appendTo(outLog.toFile()));

        logger.info("Starting local MySQL (mysqld={}) on {}:{} using data dir {}",
                mysqldExe, LOCAL_MYSQL_HOST, LOCAL_MYSQL_PORT, LOCAL_MYSQL_DATA_DIR.toAbsolutePath());

        localMySqlProcess = pb.start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            Process p = localMySqlProcess;
            if (p != null && p.isAlive()) {
                p.destroy();
                try {
                    if (!p.waitFor(5, TimeUnit.SECONDS)) {
                        p.destroyForcibly();
                    }
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            }
        }, "gathergate-local-mysql-shutdown"));

        // Wait up to ~15s for MySQL to accept TCP connections.
        int attempts = 30;
        while (attempts-- > 0) {
            if (isTcpPortOpen(LOCAL_MYSQL_HOST, LOCAL_MYSQL_PORT, 250)) {
                logger.info("Local MySQL is ready on {}:{}", LOCAL_MYSQL_HOST, LOCAL_MYSQL_PORT);
                return;
            }
            Thread.sleep(500);
        }

        throw new IOException("Local MySQL did not start in time. Check " + LOCAL_MYSQL_LOG_FILE.toAbsolutePath());
    }

    private static Path findMysqldExecutable() {
        String sys = System.getProperty("gathergate.mysqld.path");
        if (sys != null && !sys.isBlank()) {
            Path p = Paths.get(sys.trim());
            if (Files.isRegularFile(p)) {
                return p;
            }
        }

        String env = System.getenv("GATHERGATE_MYSQLD_PATH");
        if (env != null && !env.isBlank()) {
            Path p = Paths.get(env.trim());
            if (Files.isRegularFile(p)) {
                return p;
            }
        }

        // Common default install location
        Path common = Paths.get("C:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysqld.exe");
        if (Files.isRegularFile(common)) {
            return common;
        }

        List<Path> candidates = new ArrayList<>();
        candidates.addAll(scanForMysqld(Paths.get("C:\\Program Files\\MySQL")));
        candidates.addAll(scanForMysqld(Paths.get("C:\\Program Files (x86)\\MySQL")));

        return candidates.stream()
                .sorted(Comparator.comparing(Path::toString).reversed())
                .findFirst()
                .orElse(null);
    }

    private static List<Path> scanForMysqld(Path root) {
        List<Path> results = new ArrayList<>();
        if (root == null || !Files.isDirectory(root)) {
            return results;
        }

        try {
            try (var stream = Files.list(root)) {
                stream.filter(Files::isDirectory).forEach(dir -> {
                    Path exe = dir.resolve("bin").resolve("mysqld.exe");
                    if (Files.isRegularFile(exe)) {
                        results.add(exe);
                    }
                });
            }
        } catch (Exception ignored) {
        }
        return results;
    }

    private static Properties loadPropertiesFromDisk() {
        Properties props = new Properties();

        Path[] candidates = new Path[] {
                Paths.get(CONFIG_FILE_NAME),
                userHomeConfigPath()
        };

        for (Path candidate : candidates) {
            if (candidate == null || !Files.isRegularFile(candidate)) {
                continue;
            }

            try (InputStream in = Files.newInputStream(candidate)) {
                props.load(in);
                logger.info("Loaded DB config from {}", candidate.toAbsolutePath());
                return props;
            } catch (Exception e) {
                logger.warn("Failed reading config file {}: {}", candidate.toAbsolutePath(), e.getMessage());
            }
        }

        return props;
    }

    private static Path userHomeConfigPath() {
        String userHome = System.getProperty("user.home");
        if (userHome == null || userHome.isBlank()) {
            return null;
        }
        return Paths.get(userHome, ".gathergate", CONFIG_FILE_NAME);
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }

    private static String firstNonNull(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static int parseInt(String value, int fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private static String sanitizeJdbcUrl(String jdbcUrl) {
        if (jdbcUrl == null) {
            return null;
        }
        return jdbcUrl.replaceAll("(?i)(password=)[^&]*", "$1***");
    }

    /**
     * Get a connection from the pool
     */
    public static Connection getConnection() throws SQLException {
        if (dataSource == null) {
            synchronized (DatabaseConnection.class) {
                if (dataSource == null) {
                    initializeDataSource();
                }
            }
        }
        if (dataSource == null) {
            throw new SQLException(
                    "Database connection pool is not initialized. Check MySQL is running and your DB settings in "
                            + CONFIG_FILE_NAME + " (or env vars GATHERGATE_DB_* / system properties gathergate.db.*).");
        }
        return dataSource.getConnection();
    }

    /**
     * Close the connection pool
     */
    public static void closePool() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
            logger.info("Database connection pool closed");
        }
    }

    /**
     * Check if database connection is available
     */
    public static boolean isConnected() {
        try {
            Connection conn = getConnection();
            conn.close();
            return true;
        } catch (SQLException e) {
            logger.warn("Database connection check failed", e);
            return false;
        }
    }

    private static final class DbConfig {
        private final String driverClassName;
        private final String jdbcUrl;
        private final String username;
        private final String password;
        private final int maxPoolSize;
        private final int minIdle;

        private DbConfig(
                String driverClassName,
                String jdbcUrl,
                String username,
                String password,
                int maxPoolSize,
                int minIdle) {
            this.driverClassName = driverClassName;
            this.jdbcUrl = jdbcUrl;
            this.username = username;
            this.password = password;
            this.maxPoolSize = maxPoolSize;
            this.minIdle = minIdle;
        }
    }

    private static final class JdbcTarget {
        private final String host;
        private final int port;

        private JdbcTarget(String host, int port) {
            this.host = host;
            this.port = port;
        }

        private static JdbcTarget tryParseMySql(String jdbcUrl) {
            if (jdbcUrl == null) {
                return null;
            }
            String prefix = "jdbc:mysql://";
            if (!jdbcUrl.startsWith(prefix)) {
                return null;
            }

            String remainder = jdbcUrl.substring(prefix.length());
            int slashIdx = remainder.indexOf('/');
            if (slashIdx <= 0) {
                return null;
            }

            String hostPort = remainder.substring(0, slashIdx);
            String host;
            int port = 3306;

            int colonIdx = hostPort.lastIndexOf(':');
            if (colonIdx > 0 && colonIdx < hostPort.length() - 1) {
                host = hostPort.substring(0, colonIdx);
                try {
                    port = Integer.parseInt(hostPort.substring(colonIdx + 1));
                } catch (Exception e) {
                    return null;
                }
            } else {
                host = hostPort;
            }

            host = host.trim();
            if (host.isEmpty()) {
                return null;
            }

            return new JdbcTarget(host, port);
        }
    }
}
