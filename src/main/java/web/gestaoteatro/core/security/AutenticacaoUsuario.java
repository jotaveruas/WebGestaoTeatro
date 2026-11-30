package web.gestaoteatro.core.security;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import web.gestaoteatro.usuario.repository.UsuarioRepository;

@Service
public class AutenticacaoUsuario implements UserDetailsService {
    static final String ALGORITMO = "pbkdf2@SpringSecurity_v5_8";
    private final UsuarioRepository usuarios;

    public AutenticacaoUsuario(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String login) {
        var encontrados = usuarios.findByLoginIgnoreCase(login.strip());
        if (encontrados.size() != 1) {
            throw new UsernameNotFoundException("Credenciais inválidas.");
        }
        var usuario = encontrados.getFirst();
        // Somente hashes gravados pelo cadastro são utilizáveis como credencial.
        if (!usuario.getSenha().matches("\\{" + ALGORITMO + "\\}[0-9a-f]{96}") || usuario.getPapeis().isEmpty()) {
            throw new UsernameNotFoundException("Credenciais inválidas.");
        }
        return User.withUsername(usuario.getLogin())
                .password(usuario.getSenha())
                .roles(usuario.getPapeis().stream().map(Enum::name).toArray(String[]::new))
                .disabled(!usuario.isAtivo())
                .build();
    }
}
