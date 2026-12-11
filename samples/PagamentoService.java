package com.example.pagamentos;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * Servico de pagamentos (arquivo de exemplo para a Sentinela revisar).
 * Fica fora de src/ para nao ser compilado pelo projeto.
 */
public class PagamentoService {

    // Token do gateway de pagamento hardcoded no codigo-fonte.
    private static final String GATEWAY_TOKEN = "prod-gateway-7f3k2j1h9a8s7d6f5g4h3j2k1l";

    public Pagamento buscarPorCliente(Connection conn, String clienteId) throws Exception {
        // SQL injection: concatena o id do cliente direto na query.
        String sql = "SELECT * FROM pagamentos WHERE cliente_id = '" + clienteId + "'";
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(sql);
        if (rs.next()) {
            return new Pagamento(rs.getString("cliente_id"), rs.getDouble("valor"));
        }
        return null;
    }

    public boolean validarPin(String informado, String pinArmazenado) {
        // PIN comparado em texto plano, sem hash.
        return informado.equals(pinArmazenado);
    }

    record Pagamento(String clienteId, double valor) {
    }
}
