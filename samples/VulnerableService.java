package com.example.demo;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Arquivo de EXEMPLO com falhas plantadas de proposito, para o agente achar.
 * (Fica fora de src/ para nao ser compilado pelo projeto.)
 */
public class VulnerableService {

    // Segredo hardcoded no codigo-fonte.
    private static final String API_KEY = "sk-prod-8f3k2j1h9a8s7d6f5g4h3j2k1l";

    public User findUser(Connection conn, String username) throws SQLException {
        // SQL injection: concatenacao de input direto na query.
        String sql = "SELECT * FROM users WHERE username = '" + username + "'";
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(sql);
        if (rs.next()) {
            return new User(rs.getString("username"), rs.getString("password"));
        }
        return null;
    }

    public boolean checkPassword(String input, String storedPlainText) {
        // Senha armazenada/comparada em texto plano.
        return input.equals(storedPlainText);
    }

    record User(String username, String password) {
    }
}
