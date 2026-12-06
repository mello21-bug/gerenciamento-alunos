package br.com.gerenciamento.controller;

import br.com.gerenciamento.model.Usuario;
import br.com.gerenciamento.repository.UsuarioRepository;
import br.com.gerenciamento.service.ServiceUsuario;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

// Teste de integração: a requisição passa pelo controller, pelo service, pelo
// repository e chega ao banco HSQLDB de verdade (sem mocks).
@RunWith(SpringRunner.class)
// Banco em memória só para estes testes: o HSQLDB do servidor não é tocado.
// (O contador de ids do banco não volta atrás nem com rollback, e isso quebrava o getById já existente.)
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:hsqldb:mem:testes_integracao",
        "spring.datasource.username=SA",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@Transactional // rollback ao final de cada teste: o banco não acumula dados de teste
public class UsuarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ServiceUsuario serviceUsuario;

    @Autowired
    private UsuarioRepository usuarioRepository;

    // Teste obrigatório: POST /salvarUsuario com usuário válido e e-mail novo
    @Test
    public void salvarUsuarioValidoCadastraERedirecionaParaLogin() throws Exception {
        String email = "controller.novo@exemplo.com";

        mockMvc.perform(post("/salvarUsuario")
                        .param("email", email)
                        .param("user", "usuario_ctrl")
                        .param("senha", "senha123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));

        // o cadastro foi realizado pelo service: o usuário agora existe no banco
        Usuario salvo = usuarioRepository.findByEmail(email);
        Assert.assertNotNull(salvo);
        Assert.assertEquals("usuario_ctrl", salvo.getUser());
    }

    @Test
    public void paginaInicialRetornaViewDeLoginComUsuarioVazio() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("login/login"))
                .andExpect(model().attributeExists("usuario"));
    }

    @Test
    public void loginComCredenciaisValidasGuardaUsuarioNaSessaoEVaiParaHome() throws Exception {
        Usuario usuario = new Usuario();
        usuario.setEmail("login.ctrl@exemplo.com");
        usuario.setUser("login_ctrl");
        usuario.setSenha("senha123");
        serviceUsuario.salvarUsuario(usuario); // o service grava a senha em MD5

        mockMvc.perform(post("/login")
                        .param("user", "login_ctrl")
                        .param("senha", "senha123")) // o controller aplica o MD5 antes de buscar
                .andExpect(status().isOk())
                .andExpect(view().name("home/index"))
                .andExpect(request().sessionAttribute("usuarioLogado", notNullValue()));
    }

    @Test
    public void loginComUsuarioInexistenteNaoCriaSessao() throws Exception {
        // pelo código atual do controller, o login que falha devolve a página de cadastro
        mockMvc.perform(post("/login")
                        .param("user", "usuario_inexistente")
                        .param("senha", "qualquer"))
                .andExpect(status().isOk())
                .andExpect(view().name("login/cadastro"))
                .andExpect(request().sessionAttributeDoesNotExist("usuarioLogado"));
    }
}
