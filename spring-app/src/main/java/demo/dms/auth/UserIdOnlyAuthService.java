package demo.dms.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 開發階段認證：使用者表內 USER_ID 存在即通過，不驗密碼。
 * 使用者表以 JdbcTemplate 直查（不走 JPA entity），避免 Hibernate ddl-auto
 * 在本 schema 誤建同名空表、遮蔽既有的 PUBLIC SYNONYM。
 * 表名由 dms.auth.user-table 設定（例如 MUI0USER 或 FUI0.FUI0_USER）。
 */
@Service
public class UserIdOnlyAuthService implements AuthService {

    private final JdbcTemplate jdbc;
    private final String userTable;

    public UserIdOnlyAuthService(JdbcTemplate jdbc,
                                 @Value("${dms.auth.user-table:MUI0USER}") String userTable) {
        if (!userTable.matches("[A-Za-z0-9_.$#]+")) {
            throw new IllegalArgumentException("Invalid user table name: " + userTable);
        }
        this.jdbc = jdbc;
        this.userTable = userTable;
    }

    @Override
    public String authenticate(String userId, String password) {
        String trimmed = userId == null ? "" : userId.trim();
        if (trimmed.isEmpty()) {
            throw new BadCredentialsException("請輸入帳號");
        }
        List<String> found = jdbc.queryForList(
                "SELECT TRIM(USER_ID) FROM " + userTable + " WHERE UPPER(TRIM(USER_ID)) = UPPER(?)",
                String.class, trimmed);
        if (found.isEmpty()) {
            throw new BadCredentialsException("帳號不存在");
        }
        return found.get(0);
    }
}
