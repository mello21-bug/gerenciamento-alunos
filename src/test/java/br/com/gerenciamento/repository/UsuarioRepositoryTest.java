package br.com.gerenciamento.repository;

import br.com.gerenciamento.model.Usuario;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.transaction.annotation.Transactional;

@RunWith(SpringRunner.class)
// Banco em memória só para estes testes: o HSQLDB do servidor não é tocado.
// (O contador de ids do banco não volta atrás nem com rollback, e isso quebrava o getById já existente.)
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:hsqldb:mem:testes_unitarios",
        "spring.datasource.username=SA",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional // rollback ao final de cada teste: o banco não acumula dados de teste
public class UsuarioRepositoryTest {

    @Autowired
    private UsuarioRepository usuarioRepository;

    private Usuario criarUsuario(String email, String user, String senha) {
        Usuario usuario = new Usuario();
        usuario.setEmail(email);
        usuario.setUser(user);
        usuario.setSenha(senha);
        return usuario;
    }

    // Teste obrigatório, parte 1: e-mail cadastrado retorna o usuário esperado
    @Test
    public void findByEmailRetornaUsuarioCadastrado() {
        Usuario salvo = usuarioRepository.save(
                criarUsuario("repo.teste@exemplo.com", "usuario_repo", "hash123"));

        Usuario encontrado = usuarioRepository.findByEmail("repo.teste@exemplo.com");

        Assert.assertNotNull(encontrado);
        Assert.assertEquals(salvo.getId(), encontrado.getId());
        Assert.assertEquals("usuario_repo", encontrado.getUser());
    }

    // Teste obrigatório, parte 2: e-mail inexistente retorna null
    @Test
    public void findByEmailInexistenteRetornaNull() {
        Usuario encontrado = usuarioRepository.findByEmail("nao.existe@exemplo.com");

        Assert.assertNull(encontrado);
    }

    @Test
    public void buscarLoginComCredenciaisCorretasRetornaUsuario() {
        usuarioRepository.save(criarUsuario("login.repo@exemplo.com", "usuario_login", "hash123"));

        Usuario encontrado = usuarioRepository.buscarLogin("usuario_login", "hash123");

        Assert.assertNotNull(encontrado);
        Assert.assertEquals("login.repo@exemplo.com", encontrado.getEmail());
    }

    @Test
    public void buscarLoginComSenhaErradaRetornaNull() {
        usuarioRepository.save(criarUsuario("senha.errada@exemplo.com", "usuario_senha", "hash123"));

        Usuario encontrado = usuarioRepository.buscarLogin("usuario_senha", "outraSenha");

        Assert.assertNull(encontrado);
    }
}
