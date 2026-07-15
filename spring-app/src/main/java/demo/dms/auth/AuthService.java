package demo.dms.auth;

/**
 * 認證抽象層。目前為開發階段實作（只查 USER_ID 存在）；
 * 日後要驗 USER_PASSWORD 或改接 AD/LDAP，替換實作即可。
 */
public interface AuthService {

    /**
     * 驗證成功回傳正規化後的 userId，失敗丟 BadCredentialsException。
     */
    String authenticate(String userId, String password);
}
