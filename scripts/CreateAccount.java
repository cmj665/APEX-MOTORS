import java.sql.DriverManager;
import java.util.Arrays;
import java.util.Set;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class CreateAccount {
    public static void main(String[] args) throws Exception {
        if (args.length != 3 || args[0].isBlank() || args[0].length() > 50
                || !Set.of("CUSTOMER", "ADMIN").contains(args[1])
                || !Set.of("ENABLED", "DISABLED").contains(args[2])) {
            throw new IllegalArgumentException("Usage: CreateAccount username CUSTOMER|ADMIN ENABLED|DISABLED");
        }
        var console = System.console();
        char[] secret = console == null ? System.getenv("APEX_ACCOUNT_PASSWORD").toCharArray()
            : console.readPassword("Account password: ");
        String password = new String(secret);
        Arrays.fill(secret, '\0');
        if (password.length() < 8 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Minimum 8 characters, maximum 72 UTF-8 bytes");
        }
        String hash = new BCryptPasswordEncoder().encode(password);
        try (var db = DriverManager.getConnection(System.getenv("SPRING_DATASOURCE_URL"),
                System.getenv("SPRING_DATASOURCE_USERNAME"), System.getenv("SPRING_DATASOURCE_PASSWORD"));
             var insert = db.prepareStatement("""
                INSERT INTO `user`(username, password_hash, role, status) VALUES (?,?,?,?)
                """)) {
            insert.setString(1, args[0]);
            insert.setString(2, hash);
            insert.setString(3, args[1]);
            insert.setString(4, args[2]);
            insert.executeUpdate();
        }
    }
}
