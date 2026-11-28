package br.puc.moedaestudantil.model;

/** O que o sistema precisa saber de qualquer pessoa ou empresa que faz login. */
public interface Usuario {

    Long getId();

    String getNome();

    TipoUsuario getTipo();

    boolean autenticar(String senha);
}
