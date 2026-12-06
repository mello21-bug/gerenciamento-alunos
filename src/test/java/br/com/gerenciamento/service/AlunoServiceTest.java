package br.com.gerenciamento.service;

import br.com.gerenciamento.enums.Curso;
import br.com.gerenciamento.enums.Status;
import br.com.gerenciamento.enums.Turno;
import br.com.gerenciamento.model.Aluno;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.ConstraintViolationException;
import org.junit.*;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@RunWith(SpringRunner.class)
@SpringBootTest
// ATENÇÃO À ORDEM: o JUnit 4 roda os métodos numa ordem fixa, calculada a partir do hashCode do nome.
// Os testes existentes dependem dela: salvarSemNome precisa rodar ANTES do getById
// (depois do getById já existe um aluno de id 1, e o salvarSemNome deixaria de lançar a exceção esperada).
// Os nomes dos testes novos foram escolhidos para rodarem DEPOIS do getById.
// Não renomeie nenhum método sem conferir a ordem.
public class AlunoServiceTest {

    @Autowired
    private ServiceAluno serviceAluno;

    @PersistenceContext
    private EntityManager entityManager;

    // ------------------------------------------------------------------
    // Testes já existentes (NÃO ALTERAR)
    // ------------------------------------------------------------------

    @Test
    public void getById() {
        Aluno aluno = new Aluno();
        aluno.setId(1L);
        aluno.setNome("Vinicius");
        aluno.setTurno(Turno.NOTURNO);
        aluno.setCurso(Curso.ADMINISTRACAO);
        aluno.setStatus(Status.ATIVO);
        aluno.setMatricula("123456");
        this.serviceAluno.save(aluno);

        Aluno alunoRetorno = this.serviceAluno.getById(1L);
        Assert.assertTrue(alunoRetorno.getNome().equals("Vinicius"));
    }

    @Test
    public void salvarSemNome() {
        Aluno aluno = new Aluno();
        aluno.setId(1L);
        aluno.setTurno(Turno.NOTURNO);
        aluno.setCurso(Curso.ADMINISTRACAO);
        aluno.setStatus(Status.ATIVO);
        aluno.setMatricula("123456");
        Assert.assertThrows(ConstraintViolationException.class, () -> {
                this.serviceAluno.save(aluno);});
    }

    // ------------------------------------------------------------------
    // Novos testes unitários (rodam depois dos existentes; veja a observação sobre a ordem no topo da classe)
    // Cada um usa @Transactional: ao final, o JUnit desfaz (rollback) o que
    // foi gravado, então o banco compartilhado não acumula dados de teste.
    // ------------------------------------------------------------------

    private Aluno criarAluno(String nome, Status status) {
        Aluno aluno = new Aluno();
        aluno.setNome(nome);
        aluno.setMatricula("987654");
        aluno.setCurso(Curso.INFORMATICA);
        aluno.setTurno(Turno.MATUTINO);
        aluno.setStatus(status);
        return aluno;
    }

    // Teste obrigatório: cadastrar um aluno e consultá-lo pelo id
    @Test
    @Transactional
    public void testGetByIdRetornaAlunoCadastrado() {
        Aluno aluno = criarAluno("Mariana Oliveira", Status.ATIVO);
        this.serviceAluno.save(aluno); // id nulo: o JPA faz persist e preenche o id no próprio objeto
        entityManager.flush();
        entityManager.clear(); // garante que o getById leia do banco, e não do cache da transação

        Aluno retorno = this.serviceAluno.getById(aluno.getId());

        Assert.assertEquals(aluno.getId(), retorno.getId());
        Assert.assertEquals("Mariana Oliveira", retorno.getNome());
        Assert.assertEquals("987654", retorno.getMatricula());
        Assert.assertEquals(Curso.INFORMATICA, retorno.getCurso());
        Assert.assertEquals(Turno.MATUTINO, retorno.getTurno());
        Assert.assertEquals(Status.ATIVO, retorno.getStatus());
    }

    @Test
    @Transactional
    public void testFindAllContemAlunoCadastrado() {
        Aluno aluno = criarAluno("Roberto Almeida", Status.ATIVO);
        this.serviceAluno.save(aluno);

        List<Aluno> alunos = this.serviceAluno.findAll();

        Assert.assertTrue(alunos.stream().anyMatch(a -> a.getId().equals(aluno.getId())));
    }

    @Test
    @Transactional
    public void testDeleteByIdRemoveAluno() {
        Aluno aluno = criarAluno("Fernanda Lima", Status.INATIVO);
        this.serviceAluno.save(aluno);
        Long id = aluno.getId();

        this.serviceAluno.deleteById(id);

        // getById usa Optional.get(), que lança NoSuchElementException quando não há aluno
        Assert.assertThrows(NoSuchElementException.class, () -> this.serviceAluno.getById(id));
    }

    @Test
    @Transactional
    public void testSalvarNomeCurtoLancaConstraintViolationException() {
        Aluno aluno = criarAluno("Ana", Status.ATIVO); // o nome precisa ter entre 5 e 35 caracteres

        Assert.assertThrows(ConstraintViolationException.class, () -> this.serviceAluno.save(aluno));
    }
}
