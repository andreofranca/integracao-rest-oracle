package br.com.exemplo.integracao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import javax.sql.DataSource;

/**
 * Persistência do log de integração no Oracle.
 * A chave de idempotência é única: registrar duas vezes a mesma
 * chave devolve "já existe" em vez de duplicar o efeito.
 * SQL parametrizado sempre — nada de concatenar valor em SQL.
 */
public class LogIntegracaoRepository {

    private final DataSource dataSource;

    public LogIntegracaoRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /** @return true se registrou agora; false se a chave já existia. */
    public boolean registrarPendente(String chave, String direcao,
                                     String recurso, String payloadResumo)
            throws SQLException {
        String sql = """
                INSERT INTO log_integracao
                  (chave_idempotencia, direcao, recurso, status, payload_resumo)
                VALUES (?, ?, ?, 'PENDENTE', ?)
                """;
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, chave);
            ps.setString(2, direcao);
            ps.setString(3, recurso);
            ps.setString(4, payloadResumo);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            if (e.getErrorCode() == 1) { // ORA-00001: chave duplicada
                return false;
            }
            throw e;
        }
    }

    public void atualizarStatus(String chave, String status, int tentativas,
                                Integer httpStatus, String mensagem)
            throws SQLException {
        String sql = """
                UPDATE log_integracao
                   SET status = ?, tentativas = ?, http_status = ?,
                       mensagem = ?, atualizado_em = SYSDATE
                 WHERE chave_idempotencia = ?
                """;
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, tentativas);
            if (httpStatus == null) {
                ps.setNull(3, java.sql.Types.NUMERIC);
            } else {
                ps.setInt(3, httpStatus);
            }
            ps.setString(4, mensagem);
            ps.setString(5, chave);
            ps.executeUpdate();
        }
    }
}
