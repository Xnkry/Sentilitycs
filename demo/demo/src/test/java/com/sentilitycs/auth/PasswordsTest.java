package com.sentilitycs.auth;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PasswordsTest {
    @Test void saltsAndVerifiesPasswords() {
        String password="correct horse battery staple";
        String first=Passwords.hash(password),second=Passwords.hash(password);
        assertNotEquals(first,second); assertFalse(first.contains(password));
        assertTrue(Passwords.verify(password,first)); assertFalse(Passwords.verify("wrong",first));
        assertFalse(Passwords.verify(password,"malformed"));
        assertFalse(Passwords.verify(password,"999999999:AAAA:AAAA"));
    }
    @Test void rejectsInvalidRegistrationBeforeDatabaseAccess() {
        AuthService service=new AuthService();
        assertThrows(IllegalArgumentException.class,()->service.authenticate(true,"Name","bad address","a long password"));
        assertThrows(IllegalArgumentException.class,()->service.authenticate(true,"Name","a@example.com","short"));
        assertThrows(IllegalArgumentException.class,()->service.authenticate(true," ","a@example.com","a long password"));
    }
}
