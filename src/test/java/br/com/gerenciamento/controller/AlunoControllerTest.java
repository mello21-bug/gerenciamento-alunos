package br.com.gerenciamento.controller;

import br.com.gerenciamento.enums.Curso;
import br.com.gerenciamento.enums.Status;
import br.com.gerenciamento.enums.Turno;
import br.com.gerenciamento.model.Aluno;
import br.com.gerenciamento.repository.AlunoRepository;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

// Teste de integração: a requisição passa pelo controller, pelo service, pelo
// repository e chega ao banco HSQLDB de verdade (sem mocks). O MockMvc só
// simula o navegador, então não é preciso subir o servidor na porta 8080.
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
public class AlunoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AlunoRepository alunoRepository;

    private Aluno criarAluno(String nome, Status status) {
        Aluno aluno = new Aluno();
        aluno.setNome(nome);
        aluno.setMatricula("444444");
        aluno.setCurso(Curso.INFORMATICA);
        aluno.setTurno(Turno.MATUTINO);
        aluno.setStatus(status);
        return aluno;
    }

    private boolean contemId(List<Aluno> alunos, Long id) {
        return alunos.stream().anyMatch(a -> a.getId().equals(id));
    }

    // Teste obrigatório: GET /alunos-ativos
    @Test
    @SuppressWarnings("unchecked")
    public void alunosAtivosRetornaViewEListaDeAlunosAtivos() throws Exception {
        Aluno ativo = alunoRepository.save(criarAluno("Carlos Ativo Teste", Status.ATIVO));
        Aluno inativo = alunoRepository.save(criarAluno("Beatriz Inativa Teste", Status.INATIVO));

        MvcResult resultado = mockMvc.perform(get("/alunos-ativos"))
                .andExpect(status().isOk())
                .andExpect(view().name("Aluno/alunos-ativos"))
                .andExpect(model().attributeExists("alunosAtivos"))
                .andReturn();

        List<Aluno> lista = (List<Aluno>) resultado.getModelAndView().getModel().get("alunosAtivos");
        Assert.assertTrue(contemId(lista, ativo.getId()));
        Assert.assertFalse(contemId(lista, inativo.getId()));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void alunosAdicionadosRetornaViewEListaDeAlunos() throws Exception {
        Aluno aluno = alunoRepository.save(criarAluno("Helena Costa", Status.ATIVO));

        MvcResult resultado = mockMvc.perform(get("/alunos-adicionados"))
                .andExpect(status().isOk())
                .andExpect(view().name("Aluno/listAlunos"))
                .andExpect(model().attributeExists("alunosList"))
                .andReturn();

        List<Aluno> lista = (List<Aluno>) resultado.getModelAndView().getModel().get("alunosList");
        Assert.assertTrue(contemId(lista, aluno.getId()));
    }

    @Test
    public void inserirAlunoValidoSalvaERedirecionaParaListagem() throws Exception {
        mockMvc.perform(post("/InsertAlunos")
                        .param("nome", "Aluno Via Controller")
                        .param("matricula", "20260001")
                        .param("curso", "INFORMATICA")
                        .param("status", "ATIVO")
                        .param("turno", "MATUTINO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/alunos-adicionados"));

        Assert.assertFalse(alunoRepository.findByNomeContainingIgnoreCase("Aluno Via Controller").isEmpty());
    }

    @Test
    public void inserirAlunoInvalidoVoltaParaFormularioENaoSalva() throws Exception {
        mockMvc.perform(post("/InsertAlunos")
                        .param("nome", "Zqx") // menos de 5 caracteres: viola a validação
                        .param("matricula", "20260002")
                        .param("curso", "INFORMATICA")
                        .param("status", "ATIVO")
                        .param("turno", "MATUTINO"))
                .andExpect(status().isOk())
                .andExpect(view().name("Aluno/formAluno"));

        Assert.assertTrue(alunoRepository.findByNomeContainingIgnoreCase("Zqx").isEmpty());
    }
}
