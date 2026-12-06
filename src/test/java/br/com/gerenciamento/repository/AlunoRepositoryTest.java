package br.com.gerenciamento.repository;

import br.com.gerenciamento.enums.Curso;
import br.com.gerenciamento.enums.Status;
import br.com.gerenciamento.enums.Turno;
import br.com.gerenciamento.model.Aluno;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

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
public class AlunoRepositoryTest {

    @Autowired
    private AlunoRepository alunoRepository;

    @PersistenceContext
    private EntityManager entityManager;

    private Aluno criarAluno(String nome, Status status) {
        Aluno aluno = new Aluno();
        aluno.setNome(nome);
        aluno.setMatricula("555555");
        aluno.setCurso(Curso.INFORMATICA);
        aluno.setTurno(Turno.MATUTINO);
        aluno.setStatus(status);
        return aluno;
    }

    private boolean contemId(List<Aluno> alunos, Long id) {
        return alunos.stream().anyMatch(a -> a.getId().equals(id));
    }

    // Teste obrigatório: um aluno ATIVO e um INATIVO, só o ativo deve voltar.
    // O banco pode ter outros alunos (de outros testes ou do uso do sistema),
    // por isso o teste confere os alunos que ele mesmo criou, e não o tamanho da lista.
    @Test
    public void findByStatusAtivoRetornaApenasAlunosAtivos() {
        Aluno ativo = alunoRepository.save(criarAluno("Paulo Ativo Teste", Status.ATIVO));
        Aluno inativo = alunoRepository.save(criarAluno("Paula Inativa Teste", Status.INATIVO));

        List<Aluno> ativos = alunoRepository.findByStatusAtivo();

        Assert.assertTrue(contemId(ativos, ativo.getId()));
        Assert.assertFalse(contemId(ativos, inativo.getId()));
        Assert.assertTrue(ativos.stream().allMatch(a -> a.getStatus() == Status.ATIVO));
    }

    @Test
    public void findByStatusInativoRetornaApenasAlunosInativos() {
        Aluno ativo = alunoRepository.save(criarAluno("Marcos Ativo Teste", Status.ATIVO));
        Aluno inativo = alunoRepository.save(criarAluno("Marta Inativa Teste", Status.INATIVO));

        List<Aluno> inativos = alunoRepository.findByStatusInativo();

        Assert.assertTrue(contemId(inativos, inativo.getId()));
        Assert.assertFalse(contemId(inativos, ativo.getId()));
        Assert.assertTrue(inativos.stream().allMatch(a -> a.getStatus() == Status.INATIVO));
    }

    @Test
    public void findByNomeContainingIgnoreCaseIgnoraMaiusculasEMinusculas() {
        Aluno aluno = alunoRepository.save(criarAluno("Zuleide Ferreira", Status.ATIVO));

        List<Aluno> resultado = alunoRepository.findByNomeContainingIgnoreCase("zULEIDE");

        Assert.assertTrue(contemId(resultado, aluno.getId()));
    }

    @Test
    public void saveGeraIdEPersisteOsCampos() {
        Aluno salvo = alunoRepository.save(criarAluno("Gabriel Souza", Status.ATIVO));
        entityManager.flush();
        entityManager.clear(); // força a próxima leitura a ir ao banco, e não ao cache da transação

        Optional<Aluno> encontrado = alunoRepository.findById(salvo.getId());

        Assert.assertTrue(encontrado.isPresent());
        Assert.assertEquals("Gabriel Souza", encontrado.get().getNome());
        Assert.assertEquals(Status.ATIVO, encontrado.get().getStatus());
    }
}
