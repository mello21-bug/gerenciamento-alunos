package br.com.gerenciamento.service;

import br.com.gerenciamento.exception.EmailExistsException;
import br.com.gerenciamento.model.Usuario;
import br.com.gerenciamento.repository.UsuarioRepository;
import br.com.gerenciamento.util.Util;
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
public class UsuarioServiceTest {

    @Autowired
    private ServiceUsuario serviceUsuario;

    @Autowired
    private UsuarioRepository usuarioRepository;

    private Usuario criarUsuario(String email, String user) {
        Usuario usuario = new Usuario();
        usuario.setEmail(email);
        usuario.setUser(user);
        usuario.setSenha("senha123");
        return usuario;
    }

    @Test
    public void salvarUsuarioComEmailNovoPersisteUsuario() throws Exception {
        this.serviceUsuario.salvarUsuario(criarUsuario("service.novo@exemplo.com", "usuario_novo"));

        Usuario salvo = this.usuarioRepository.findByEmail("service.novo@exemplo.com");

        Assert.assertNotNull(salvo);
        Assert.assertEquals("usuario_novo", salvo.getUser());
    }

    // Teste obrigatório: dois usuários com o mesmo e-mail
    @Test
    public void salvarUsuarioComEmailDuplicadoLancaEmailExistsException() throws Exception {
        this.serviceUsuario.salvarUsuario(criarUsuario("duplicado@exemplo.com", "usuario_um"));
        Usuario segundo = criarUsuario("duplicado@exemplo.com", "usuario_dois");

        Assert.assertThrows(EmailExistsException.class, () -> this.serviceUsuario.salvarUsuario(segundo));
    }

    @Test
    public void salvarUsuarioCriptografaSenhaComMd5() throws Exception {
        this.serviceUsuario.salvarUsuario(criarUsuario("cripto@exemplo.com", "usuario_cripto"));

        Usuario salvo = this.usuarioRepository.findByEmail("cripto@exemplo.com");

        Assert.assertNotEquals("senha123", salvo.getSenha());
        Assert.assertEquals(Util.md5("senha123"), salvo.getSenha());
    }

    @Test
    public void loginUserComCredenciaisValidasRetornaUsuario() throws Exception {
        this.serviceUsuario.salvarUsuario(criarUsuario("login@exemplo.com", "usuario_login"));

        // a senha é guardada em MD5, então o login precisa receber o hash
        Usuario logado = this.serviceUsuario.loginUser("usuario_login", Util.md5("senha123"));

        Assert.assertNotNull(logado);
        Assert.assertEquals("login@exemplo.com", logado.getEmail());
    }
}
