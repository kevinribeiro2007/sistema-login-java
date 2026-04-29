package dao;

import conexao.Conexao;
import util.HashUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class LoginDao {

    // ================= LOGIN =================
    public String getNivelUsuario(String usuario, String senhaDigitada) {

        String sql = """
            SELECT senha, nivel
            FROM usuarios
            WHERE usuario = ?
        """;

        try (Connection con = Conexao.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, usuario);
            ResultSet rs = stmt.executeQuery();

            if (!rs.next()) {
                return null;
            }

            String senhaSalva = rs.getString("senha");
            String hashDigitado = HashUtil.gerarHash(senhaDigitada);

            if (!senhaSalva.equals(hashDigitado)) {
                registrarTentativaErrada(usuario);
                return null;
            }

            resetarTentativas(usuario);
            return rs.getString("nivel");

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null;
    }

    // ================= BLOQUEIO =================
    public boolean usuarioEstaBloqueado(String usuario) {

        String sql = """
            SELECT 1
            FROM usuarios
            WHERE usuario = ?
              AND bloqueado_ate > NOW()
        """;

        try (Connection con = Conexao.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, usuario);
            return stmt.executeQuery().next();

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    public long getMinutosRestantesBloqueio(String usuario) {

        String sql = """
            SELECT TIMESTAMPDIFF(MINUTE, NOW(), bloqueado_ate) AS minutos
            FROM usuarios
            WHERE usuario = ?
        """;

        try (Connection con = Conexao.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, usuario);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return Math.max(rs.getLong("minutos"), 0);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return 0;
    }

    // ================= SEGURANÇA =================
    private void registrarTentativaErrada(String usuario) {

        String sql = """
            UPDATE usuarios
            SET tentativas_erradas = tentativas_erradas + 1
            WHERE usuario = ?
        """;

        try (Connection con = Conexao.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, usuario);
            stmt.executeUpdate();
            verificarEBloquear(usuario);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void verificarEBloquear(String usuario) {

        String sql = """
            SELECT tentativas_erradas
            FROM usuarios
            WHERE usuario = ?
        """;

        try (Connection con = Conexao.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, usuario);
            ResultSet rs = stmt.executeQuery();

            if (rs.next() && rs.getInt("tentativas_erradas") >= 3) {
                bloquearUsuario(usuario);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void bloquearUsuario(String usuario) {

        String sql = """
            UPDATE usuarios
            SET bloqueado_ate = DATE_ADD(NOW(), INTERVAL 5 MINUTE),
                tentativas_erradas = 0
            WHERE usuario = ?
        """;

        try (Connection con = Conexao.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, usuario);
            stmt.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void resetarTentativas(String usuario) {

        String sql = """
            UPDATE usuarios
            SET tentativas_erradas = 0,
                bloqueado_ate = NULL
            WHERE usuario = ?
        """;

        try (Connection con = Conexao.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, usuario);
            stmt.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ================= CADASTRO =================
    public boolean cadastrarUsuario(
            String usuario,
            String senha,
            String nivel,
            String nomeCompleto,
            int idade,
            String email,
            int setorId
    ) {

        String sql = """
            INSERT INTO usuarios
            (usuario, senha, nivel, nome_completo, idade, email, setor_id)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        """;

        try (Connection con = Conexao.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, usuario);
            stmt.setString(2, HashUtil.gerarHash(senha));
            stmt.setString(3, nivel);
            stmt.setString(4, nomeCompleto);
            stmt.setInt(5, idade);
            stmt.setString(6, email);
            stmt.setInt(7, setorId);

            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // ================= LISTAR SIMPLES =================
    public String listarUsuariosComoString() {

        StringBuilder sb = new StringBuilder();
        String sql = "SELECT id, usuario, nivel FROM usuarios";

        try (Connection con = Conexao.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                sb.append("ID: ").append(rs.getInt("id"))
                  .append(" | Usuário: ").append(rs.getString("usuario"))
                  .append(" | Nível: ").append(rs.getString("nivel"))
                  .append("\n");
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return "Erro ao listar usuários.";
        }

        return sb.toString();
    }

    // ================= LISTAR POR SETOR =================
    public String listarUsuariosPorSetor() {

        StringBuilder sb = new StringBuilder();

        String sql = """
            SELECT s.nome AS setor, u.usuario, u.nome_completo, u.nivel
            FROM usuarios u
            LEFT JOIN setores s ON u.setor_id = s.id
            ORDER BY s.nome, u.nome_completo
        """;

        try (Connection con = Conexao.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            String setorAtual = "";

            while (rs.next()) {
                String setor = rs.getString("setor");

                if (setor == null) setor = "Não definido";

                if (!setor.equals(setorAtual)) {
                    setorAtual = setor;
                    sb.append("\n=== SETOR: ").append(setor.toUpperCase()).append(" ===\n");
                }

                sb.append("Usuário: ").append(rs.getString("usuario"))
                  .append(" | Nome: ").append(rs.getString("nome_completo"))
                  .append(" | Nível: ").append(rs.getString("nivel"))
                  .append("\n");
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return "Erro ao listar usuários por setor.";
        }

        return sb.toString();
    }

    // ================= PERFIL =================
    public String buscarPerfil(String usuario) {

        String sql = """
            SELECT u.nome_completo, u.idade, u.email, u.nivel,
                   COALESCE(s.nome, 'Não definido') AS setor,
                   u.data_cadastro
            FROM usuarios u
            LEFT JOIN setores s ON u.setor_id = s.id
            WHERE u.usuario = ?
        """;

        try (Connection con = Conexao.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, usuario);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return "Nome: " + rs.getString("nome_completo") +
                       "\nIdade: " + rs.getInt("idade") +
                       "\nEmail: " + rs.getString("email") +
                       "\nNível: " + rs.getString("nivel") +
                       "\nSetor: " + rs.getString("setor") +
                       "\nData cadastro: " + rs.getString("data_cadastro");
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return "Usuário não encontrado.";
    }

    // ================= EDITAR PERFIL =================
    public boolean editarPerfil(
            String usuario,
            String nomeCompleto,
            int idade,
            String email,
            int setorId
    ) {

        String sql = """
            UPDATE usuarios
            SET nome_completo = ?, idade = ?, email = ?, setor_id = ?
            WHERE usuario = ?
        """;

        try (Connection con = Conexao.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, nomeCompleto);
            stmt.setInt(2, idade);
            stmt.setString(3, email);
            stmt.setInt(4, setorId);
            stmt.setString(5, usuario);

            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // ================= ALTERAR SENHA =================
    public boolean alterarSenha(String usuario, String novaSenha) {

        String sql = "UPDATE usuarios SET senha = ? WHERE usuario = ?";

        try (Connection con = Conexao.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, HashUtil.gerarHash(novaSenha));
            stmt.setString(2, usuario);

            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // ================= REMOVER =================
    public boolean removerUsuario(String usuario) {

        String sql = "DELETE FROM usuarios WHERE usuario = ?";

        try (Connection con = Conexao.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, usuario);
            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}