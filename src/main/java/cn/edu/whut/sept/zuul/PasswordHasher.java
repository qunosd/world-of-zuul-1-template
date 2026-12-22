package cn.edu.whut.sept.zuul;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * 密码哈希工具。使用带随机盐的 PBKDF2-HMAC-SHA256，不在数据库中保存明文密码。
 */
public final class PasswordHasher
{
    private static final int ITERATIONS = 120000;
    private static final int KEY_LENGTH_BITS = 256;
    private static final int SALT_LENGTH_BYTES = 16;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher()
    {
    }

    /**
     * 生成一个新的随机盐。
     *
     * @return Base64 编码的盐
     */
    public static String newSalt()
    {
        byte[] salt = new byte[SALT_LENGTH_BYTES];
        RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /**
     * 计算密码哈希。
     *
     * @param password 明文密码
     * @param salt Base64 编码的盐
     * @return Base64 编码的哈希
     */
    public static String hash(String password, String salt)
    {
        if (password == null || salt == null) {
            throw new IllegalArgumentException("Password and salt must not be null.");
        }
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(),
                Base64.getDecoder().decode(salt), ITERATIONS, KEY_LENGTH_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return Base64.getEncoder().encodeToString(factory.generateSecret(spec).getEncoded());
        }
        catch (NoSuchAlgorithmException | InvalidKeySpecException ex) {
            throw new IllegalStateException("Password hashing is not available.", ex);
        }
        finally {
            spec.clearPassword();
        }
    }

    /**
     * 校验密码。
     *
     * @param password 待校验的明文密码
     * @param salt 保存的盐
     * @param expectedHash 保存的哈希
     * @return 是否匹配
     */
    public static boolean verify(String password, String salt, String expectedHash)
    {
        if (password == null || salt == null || expectedHash == null) {
            return false;
        }
        try {
            byte[] actual = Base64.getDecoder().decode(hash(password, salt));
            byte[] expected = Base64.getDecoder().decode(expectedHash);
            return MessageDigest.isEqual(actual, expected);
        }
        catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
