package com.sentilitycs.auth;
import com.sentilitycs.config.DatabaseConnection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
@EnabledIfEnvironmentVariable(named="SENTILYTICS_TEST_DATABASE",matches="true")
class AuthDatabaseTest {
    @Test void registersLogsInAndRejectsDuplicatesAndWrongPasswords() throws Exception {
        AuthService service=new AuthService();
        String email="test-"+UUID.randomUUID()+"@example.com",password="test-only-password-123";
        try {
            var registered=service.authenticate(true,"Test User",email,password);
            assertEquals(registered,service.authenticate(false,"",email.toUpperCase(),password));
            assertThrows(IllegalArgumentException.class,()->service.authenticate(false,"",email,"incorrect-password"));
            assertThrows(IllegalArgumentException.class,()->service.authenticate(true,"Duplicate",email,password));
            assertThrows(IllegalArgumentException.class,()->service.authenticate(false,"","missing-"+email,password));
            try(var c=DatabaseConnection.connect();var s=c.prepareStatement("SELECT password_hash,(SELECT COUNT(*) FROM auth_events WHERE user_id=app_users.id) AS events FROM app_users WHERE email=?")) {
                s.setString(1,email); try(var rows=s.executeQuery()) {assertTrue(rows.next());assertNotEquals(password,rows.getString(1)); assertEquals(2,rows.getInt(2));}
            }
        } finally {
            try(var c=DatabaseConnection.connect();var s=c.prepareStatement("DELETE FROM app_users WHERE email=?")) {s.setString(1,email);s.executeUpdate();}
        }
    }
}
