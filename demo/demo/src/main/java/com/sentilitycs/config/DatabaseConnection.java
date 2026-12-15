package com.sentilitycs.config;
import java.sql.*;
import java.nio.file.*;
import java.io.IOException;
import java.util.Properties;
public final class DatabaseConnection {
    public static Connection connect() throws SQLException {
        Properties local=new Properties();
        Path config=Path.of("database.properties");
        if(Files.exists(config)) {
            try(var input=Files.newInputStream(config)) {local.load(input);}
            catch(IOException e) {throw new SQLException("Cannot read local database.properties",e);}
        }
        String password=System.getenv().getOrDefault("SENTILYTICS_DB_PASSWORD",local.getProperty("password"));
        if(password==null) throw new SQLException("Set SENTILYTICS_DB_PASSWORD or password in database.properties.");
        String url=System.getenv().getOrDefault("SENTILYTICS_DB_URL",local.getProperty("url","jdbc:mariadb://127.0.0.1:3306/tp_sql?connectTimeout=5000&socketTimeout=10000"));
        String user=System.getenv().getOrDefault("SENTILYTICS_DB_USER",local.getProperty("user","sqlit"));
        return DriverManager.getConnection(url,user,password);
    }
}
