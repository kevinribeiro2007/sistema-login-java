package main;

import dao.LoginDao;
import javax.swing.JOptionPane;

public class MainGui {

    public static void main(String[] args) {

        LoginDao dao = new LoginDao();

        while (true) {

            String[] menuInicial = {"Cadastrar Usuário", "Login", "Sair"};
            int escolha = JOptionPane.showOptionDialog(
                    null,
                    "Sistema de Gestão de Usuários",
                    "Sistema",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    menuInicial,
                    menuInicial[0]
            );

            // ================= CADASTRAR =================
            if (escolha == 0) {

                String usuario = JOptionPane.showInputDialog("Login:");
                String senha = JOptionPane.showInputDialog("Senha:");
                String nivel = JOptionPane.showInputDialog("Nível (admin/usuario):");

                if (!"admin".equalsIgnoreCase(nivel)) {
                    nivel = "usuario";
                }

                String nome = JOptionPane.showInputDialog("Nome completo:");
                int idade = Integer.parseInt(JOptionPane.showInputDialog("Idade:"));
                String email = JOptionPane.showInputDialog("Email:");
                int setor = Integer.parseInt(
                        JOptionPane.showInputDialog(
                                "Setor:\n1 - RH\n2 - Administração\n3 - Financeiro\n4 - TI"
                        )
                );

                boolean ok = dao.cadastrarUsuario(
                        usuario,
                        senha,
                        nivel.toLowerCase(),
                        nome,
                        idade,
                        email,
                        setor
                );

                JOptionPane.showMessageDialog(null,
                        ok ? "Usuário cadastrado com sucesso!" : "Erro ao cadastrar usuário.");
            }

            // ================= LOGIN =================
            else if (escolha == 1) {

                String usuarioLogado = JOptionPane.showInputDialog("Usuário:");

                if (dao.usuarioEstaBloqueado(usuarioLogado)) {
                    JOptionPane.showMessageDialog(
                            null,
                            "Usuário bloqueado.\nAguarde "
                            + dao.getMinutosRestantesBloqueio(usuarioLogado) + " minuto(s)."
                    );
                    continue;
                }

                String senha = JOptionPane.showInputDialog("Senha:");
                String nivel = dao.getNivelUsuario(usuarioLogado, senha);

                if (nivel == null) {
                    JOptionPane.showMessageDialog(null, "Login ou senha inválidos.");
                    continue;
                }

                nivel = nivel.toLowerCase();

                // ================= MENU DO USUÁRIO =================
                boolean logado = true;

                while (logado) {

                    // ---------- MENU ADMIN ----------
                    if (nivel.equals("admin")) {

                        String[] menuAdmin = {
                                "Ver Meu Perfil",
                                "Editar Meu Perfil",
                                "Listar Usuários",
                                "Listar Usuários por Setor",
                                "Editar Usuário (Admin)",
                                "Alterar Senha de Usuário",
                                "Remover Usuário",
                                "Logout"
                        };

                        int op = JOptionPane.showOptionDialog(
                                null,
                                "Menu Admin",
                                "Administração",
                                JOptionPane.DEFAULT_OPTION,
                                JOptionPane.PLAIN_MESSAGE,
                                null,
                                menuAdmin,
                                menuAdmin[0]
                        );

                        switch (op) {

                            case 0:
                                JOptionPane.showMessageDialog(
                                        null,
                                        dao.buscarPerfil(usuarioLogado),
                                        "Meu Perfil",
                                        JOptionPane.INFORMATION_MESSAGE
                                );
                                break;

                            case 1:
                                editarPerfil(dao, usuarioLogado);
                                break;

                            case 2:
                                JOptionPane.showMessageDialog(
                                        null,
                                        dao.listarUsuariosComoString(),
                                        "Lista de Usuários",
                                        JOptionPane.INFORMATION_MESSAGE
                                );
                                break;

                            case 3:
                                JOptionPane.showMessageDialog(
                                        null,
                                        dao.listarUsuariosPorSetor(),
                                        "Usuários por Setor",
                                        JOptionPane.INFORMATION_MESSAGE
                                );
                                break;

                            case 4:
                                String userEditar = JOptionPane.showInputDialog(
                                        "Usuário que deseja editar:");
                                editarPerfil(dao, userEditar);
                                break;

                            case 5:
                                String userSenha = JOptionPane.showInputDialog(
                                        "Usuário para alterar senha:");
                                String novaSenha = JOptionPane.showInputDialog("Nova senha:");
                                JOptionPane.showMessageDialog(
                                        null,
                                        dao.alterarSenha(userSenha, novaSenha)
                                                ? "Senha alterada!"
                                                : "Erro ao alterar senha."
                                );
                                break;

                            case 6:
                                String userRem = JOptionPane.showInputDialog(
                                        "Usuário para remover:");
                                JOptionPane.showMessageDialog(
                                        null,
                                        dao.removerUsuario(userRem)
                                                ? "Usuário removido!"
                                                : "Erro ao remover usuário."
                                );
                                break;

                            default:
                                logado = false;
                        }

                    }
                    // ---------- MENU USUÁRIO COMUM ----------
                    else {

                        String[] menuUser = {
                                "Ver Perfil",
                                "Editar Meu Perfil",
                                "Logout"
                        };

                        int op = JOptionPane.showOptionDialog(
                                null,
                                "Menu Usuário",
                                "Usuário",
                                JOptionPane.DEFAULT_OPTION,
                                JOptionPane.PLAIN_MESSAGE,
                                null,
                                menuUser,
                                menuUser[0]
                        );

                        switch (op) {

                            case 0:
                                JOptionPane.showMessageDialog(
                                        null,
                                        dao.buscarPerfil(usuarioLogado),
                                        "Perfil",
                                        JOptionPane.INFORMATION_MESSAGE
                                );
                                break;

                            case 1:
                                editarPerfil(dao, usuarioLogado);
                                break;

                            default:
                                logado = false;
                        }
                    }
                }
            }

            // ================= SAIR =================
            else {
                JOptionPane.showMessageDialog(null, "Sistema encerrado.");
                break;
            }
        }
    }

    // ================= FUNÇÃO REUTILIZÁVEL =================
    private static void editarPerfil(LoginDao dao, String usuario) {

        String nome = JOptionPane.showInputDialog("Nome completo:");
        int idade = Integer.parseInt(JOptionPane.showInputDialog("Idade:"));
        String email = JOptionPane.showInputDialog("Email:");
        int setor = Integer.parseInt(
                JOptionPane.showInputDialog(
                        "Setor:\n1 - RH\n2 - Administração\n3 - Financeiro\n4 - TI"
                )
        );

        boolean ok = dao.editarPerfil(usuario, nome, idade, email, setor);

        JOptionPane.showMessageDialog(
                null,
                ok ? "Perfil atualizado com sucesso!" : "Erro ao atualizar perfil."
        );
    }
}