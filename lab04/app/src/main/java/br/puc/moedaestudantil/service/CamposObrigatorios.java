package br.puc.moedaestudantil.service;

import br.puc.moedaestudantil.model.Aluno;
import br.puc.moedaestudantil.model.CadastroInvalidoException;
import br.puc.moedaestudantil.model.EmpresaParceira;
import br.puc.moedaestudantil.model.Vantagem;

/**
 * Validação de campos obrigatórios no servidor. Os formulários já usam "required" no HTML,
 * mas isso não protege contra requisições feitas fora do navegador.
 */
final class CamposObrigatorios {

    private CamposObrigatorios() {
    }

    /** {@code senhaObrigatoria} é true no cadastro; na edição, senha em branco mantém a atual. */
    static void validarAluno(Aluno aluno, boolean senhaObrigatoria) {
        exigir(aluno.getNome(), "Nome");
        exigir(aluno.getLogin(), "Login");
        if (senhaObrigatoria) {
            exigir(aluno.getSenha(), "Senha");
        }
        exigir(aluno.getCpf(), "CPF");
        exigir(aluno.getRg(), "RG");
        exigir(aluno.getEndereco(), "Endereço");
        exigir(aluno.getEmail(), "E-mail");
        if (!aluno.getEmail().contains("@")) {
            throw new CadastroInvalidoException("Informe um e-mail válido.");
        }
        exigir(aluno.getCurso(), "Curso");
        if (aluno.getInstituicao() == null) {
            throw new CadastroInvalidoException("Selecione a instituição de ensino.");
        }
    }

    static void validarEmpresa(EmpresaParceira empresa, boolean senhaObrigatoria) {
        exigir(empresa.getNome(), "Nome");
        exigir(empresa.getLogin(), "Login");
        if (senhaObrigatoria) {
            exigir(empresa.getSenha(), "Senha");
        }
        exigir(empresa.getCnpj(), "CNPJ");
        exigir(empresa.getNomeFantasia(), "Nome fantasia");
        exigir(empresa.getEmail(), "E-mail");
        if (!empresa.getEmail().contains("@")) {
            throw new CadastroInvalidoException("Informe um e-mail válido.");
        }
    }

    static void validarVantagem(Vantagem vantagem) {
        exigir(vantagem.getDescricao(), "Descrição");
        exigir(vantagem.getFoto(), "Foto");
    }

    private static void exigir(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new CadastroInvalidoException("O campo " + campo + " é obrigatório.");
        }
    }
}
