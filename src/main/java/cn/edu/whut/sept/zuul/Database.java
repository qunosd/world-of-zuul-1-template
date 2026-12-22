package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * SQLite 嵌入式数据库访问层。
 *
 * <p>负责账号（注册/登录）、用户界面设置以及单机存档。
 * 每个方法使用独立的短连接，便于服务器多线程和图形界面共享同一数据库。</p>
 */
public class Database implements AutoCloseable
{
    private static final Pattern USERNAME_PATTERN = Pattern.compile("[A-Za-z0-9_]{3,20}");
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final int MAX_PASSWORD_LENGTH = 72;

    private final String jdbcUrl;

    /**
     * 创建数据库访问对象并初始化表结构。
     *
     * @param jdbcUrl SQLite JDBC URL
     */
    public Database(String jdbcUrl)
    {
        this.jdbcUrl = jdbcUrl;
        initializeSchema();
    }

    /**
     * 打开项目默认的持久化数据库，文件位于工作目录的 {@code data/zuul}。
     *
     * @return 数据库访问对象
     */
    public static Database openDefault()
    {
        try {
            Files.createDirectories(Path.of("data"));
        }
        catch (IOException ex) {
            throw new IllegalStateException("Cannot create data directory.", ex);
        }
        return new Database("jdbc:sqlite:./data/zuul.db");
    }

    /**
     * @param username 用户名
     * @return 用户名格式是否合法
     */
    public static boolean isValidUsername(String username)
    {
        return username != null && USERNAME_PATTERN.matcher(username).matches();
    }

    /**
     * @param password 密码
     * @return 密码长度和内容是否合法
     */
    public static boolean isValidPassword(String password)
    {
        return password != null
                && password.length() >= MIN_PASSWORD_LENGTH
                && password.length() <= MAX_PASSWORD_LENGTH
                && password.indexOf('\n') < 0
                && password.indexOf('\r') < 0;
    }

    private Connection connection() throws SQLException
    {
        return DriverManager.getConnection(jdbcUrl);
    }

    private void initializeSchema()
    {
        String accountsSql = "CREATE TABLE IF NOT EXISTS accounts ("
                + "username VARCHAR(32) PRIMARY KEY, "
                + "salt VARCHAR(128) NOT NULL, "
                + "password_hash VARCHAR(256) NOT NULL, "
                + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)";
        String settingsSql = "CREATE TABLE IF NOT EXISTS settings ("
                + "profile VARCHAR(64) PRIMARY KEY, "
                + "font_size INT NOT NULL, "
                + "theme VARCHAR(16) NOT NULL)";
        String savesSql = "CREATE TABLE IF NOT EXISTS saves ("
                + "profile VARCHAR(64) PRIMARY KEY, "
                + "state TEXT NOT NULL, "
                + "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)";

        try (Connection conn = connection(); Statement statement = conn.createStatement()) {
            statement.execute(accountsSql);
            statement.execute(settingsSql);
            statement.execute(savesSql);
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Cannot initialise database schema.", ex);
        }
    }

    /**
     * 注册账号。
     *
     * @param username 用户名
     * @param plainPassword 明文密码
     * @return 注册成功返回 {@code true}；用户名已存在时返回 {@code false}
     * @throws IllegalArgumentException 用户名或密码格式非法时抛出
     */
    public boolean register(String username, String plainPassword)
    {
        validateCredentials(username, plainPassword);
        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash(plainPassword, salt);
        String sql = "INSERT INTO accounts (username, salt, password_hash) VALUES (?, ?, ?)";

        try (Connection conn = connection();
                PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setString(1, username);
            statement.setString(2, salt);
            statement.setString(3, hash);
            statement.executeUpdate();
            return true;
        }
        catch (SQLException ex) {
            if (ex.getErrorCode() == 19
                    || (ex.getSQLState() != null && ex.getSQLState().startsWith("23"))) {
                return false;
            }
            throw new IllegalStateException("Cannot register account.", ex);
        }
    }

    /**
     * 校验登录信息。
     *
     * @param username 用户名
     * @param plainPassword 明文密码
     * @return 登录是否成功
     */
    public boolean authenticate(String username, String plainPassword)
    {
        if (!isValidUsername(username) || !isValidPassword(plainPassword)) {
            return false;
        }
        String sql = "SELECT salt, password_hash FROM accounts WHERE username = ?";
        try (Connection conn = connection();
                PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return false;
                }
                return PasswordHasher.verify(plainPassword,
                        result.getString("salt"), result.getString("password_hash"));
            }
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Cannot authenticate account.", ex);
        }
    }

    /**
     * @param username 用户名
     * @return 账号是否存在
     */
    public boolean accountExists(String username)
    {
        String sql = "SELECT 1 FROM accounts WHERE username = ?";
        try (Connection conn = connection();
                PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Cannot query account.", ex);
        }
    }

    private void validateCredentials(String username, String plainPassword)
    {
        if (!isValidUsername(username)) {
            throw new IllegalArgumentException(
                    "Username must be 3-20 letters, digits or underscores.");
        }
        if (!isValidPassword(plainPassword)) {
            throw new IllegalArgumentException(
                    "Password must be 6-72 characters and contain no line breaks.");
        }
    }

    /**
     * 保存用户设置。
     *
     * @param profile 用户或本地配置名
     * @param settings 设置
     */
    public void saveSettings(String profile, UserSettings settings)
    {
        String sql = "INSERT INTO settings (profile, font_size, theme) VALUES (?, ?, ?) "
                + "ON CONFLICT(profile) DO UPDATE SET "
                + "font_size = excluded.font_size, theme = excluded.theme";
        try (Connection conn = connection();
                PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setString(1, profile);
            statement.setInt(2, settings.getFontSize());
            statement.setString(3, settings.getTheme());
            statement.executeUpdate();
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Cannot save settings.", ex);
        }
    }

    /**
     * 读取用户设置，不存在时返回默认设置。
     *
     * @param profile 用户或本地配置名
     * @return 用户设置
     */
    public UserSettings loadSettings(String profile)
    {
        String sql = "SELECT font_size, theme FROM settings WHERE profile = ?";
        try (Connection conn = connection();
                PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setString(1, profile);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return UserSettings.defaults();
                }
                try {
                    return new UserSettings(result.getInt("font_size"), result.getString("theme"));
                }
                catch (IllegalArgumentException ex) {
                    return UserSettings.defaults();
                }
            }
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Cannot load settings.", ex);
        }
    }

    /**
     * 保存单机游戏状态文本。
     *
     * @param profile 存档配置名
     * @param state 由 {@link GameStateCodec} 生成的文本
     */
    public void saveGame(String profile, String state)
    {
        if (state == null) {
            throw new IllegalArgumentException("Saved state must not be null.");
        }
        String sql = "INSERT INTO saves (profile, state, updated_at) "
                + "VALUES (?, ?, CURRENT_TIMESTAMP) "
                + "ON CONFLICT(profile) DO UPDATE SET "
                + "state = excluded.state, updated_at = CURRENT_TIMESTAMP";
        try (Connection conn = connection();
                PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setString(1, profile);
            statement.setString(2, state);
            statement.executeUpdate();
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Cannot save game.", ex);
        }
    }

    /**
     * 读取游戏存档。
     *
     * @param profile 存档配置名
     * @return 存档文本；不存在时为空
     */
    public Optional<String> loadGame(String profile)
    {
        String sql = "SELECT state FROM saves WHERE profile = ?";
        try (Connection conn = connection();
                PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setString(1, profile);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return Optional.of(result.getString("state"));
                }
                return Optional.empty();
            }
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Cannot load game.", ex);
        }
    }

    /**
     * 删除存档。
     *
     * @param profile 存档配置名
     */
    public void deleteGame(String profile)
    {
        String sql = "DELETE FROM saves WHERE profile = ?";
        try (Connection conn = connection();
                PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setString(1, profile);
            statement.executeUpdate();
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Cannot delete game.", ex);
        }
    }

    @Override
    public void close()
    {
        // 每次操作使用短连接，不需要关闭长期连接。
    }
}
