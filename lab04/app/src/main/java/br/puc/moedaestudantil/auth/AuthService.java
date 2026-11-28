package br.puc.moedaestudantil.auth;

import br.puc.moedaestudantil.service.LocalizadorDeUsuarios;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Autentica o login e a senha informados, qualquer que seja o tipo de usuário. Reusa o
 * autenticar(senha) de cada entidade (comparação BCrypt).
 */
@Service
public class AuthService {

    private final LocalizadorDeUsuarios localizador;

    public AuthService(LocalizadorDeUsuarios localizador) {
        this.localizador = localizador;
    }

    public Optional<UsuarioAutenticado> autenticar(String login, String senha) {
        return localizador.porLogin(login)
                .filter(usuario -> usuario.autenticar(senha))
                .findFirst()
                .map(usuario -> new UsuarioAutenticado(
                        usuario.getTipo().name(), usuario.getId(), usuario.getNome()));
    }
}
