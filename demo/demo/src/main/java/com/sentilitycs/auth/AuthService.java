package com.sentilitycs.auth;
import com.sentilitycs.config.DatabaseConnection;
import java.sql.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
public final class AuthService {
    public record User(long id,String name) {}
    private final String dummyHash=Passwords.hash("timing-only-placeholder");
    public User authenticate(boolean register,String name,String email,String password) throws Exception {
        email=email.strip().toLowerCase(Locale.ROOT); name=name.strip();
        if(email.length()>254 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) throw new IllegalArgumentException("Enter a valid email address.");
        if(password.length()>256 || password.isEmpty() || (register && password.length()<12)) throw new IllegalArgumentException("Use a password of 12–256 characters for a new account.");
        if(register && (name.isEmpty() || name.length()>100)) throw new IllegalArgumentException("Enter a name of 1–100 characters.");
        try(Connection c=DatabaseConnection.connect()) {
            try(var input=AuthService.class.getResourceAsStream("/db/schema.sql")) {
                for(String ddl:new String(input.readAllBytes(),StandardCharsets.UTF_8).split(";"))
                    if(!ddl.isBlank()) try(Statement statement=c.createStatement()) {statement.execute(ddl);}
            }
            c.setAutoCommit(false);
            try {
                User user;
                if(register) {
                    try(PreparedStatement s=c.prepareStatement("INSERT INTO app_users(display_name,email,password_hash) VALUES(?,?,?)",Statement.RETURN_GENERATED_KEYS)) {
                        s.setString(1,name); s.setString(2,email); s.setString(3,Passwords.hash(password)); s.executeUpdate();
                        try(ResultSet keys=s.getGeneratedKeys()) { keys.next(); user=new User(keys.getLong(1),name); }
                    }
                } else {
                    try(PreparedStatement s=c.prepareStatement("SELECT id,display_name,password_hash FROM app_users WHERE email=?")) {
                        s.setString(1,email);
                        try(ResultSet rows=s.executeQuery()) {
                            boolean found=rows.next();
                            boolean valid=Passwords.verify(password,found?rows.getString("password_hash"):dummyHash);
                            if(!found || !valid) throw new IllegalArgumentException("Email or password is incorrect.");
                            user=new User(rows.getLong("id"),rows.getString("display_name"));
                        }
                    }
                }
                try(PreparedStatement s=c.prepareStatement("INSERT INTO auth_events(user_id,event_type) VALUES(?,?)")) {
                    s.setLong(1,user.id()); s.setString(2,register?"REGISTER":"SIGN_IN"); s.executeUpdate();
                }
                c.commit(); return user;
            } catch(Exception e) {
                c.rollback();
                if(e instanceof SQLException sql && sql.getErrorCode()==1062) throw new IllegalArgumentException("This email is already registered. Sign in instead.");
                throw e;
            }
        }
    }
}
