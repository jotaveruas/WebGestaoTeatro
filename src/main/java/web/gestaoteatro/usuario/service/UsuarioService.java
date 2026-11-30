package web.gestaoteatro.usuario.service;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import web.gestaoteatro.common.enums.Papel;
import web.gestaoteatro.common.exception.RegraNegocioException;
import web.gestaoteatro.espectador.Espectador;
import web.gestaoteatro.usuario.Usuario;
import web.gestaoteatro.usuario.dto.UsuarioForm;
import web.gestaoteatro.usuario.repository.UsuarioRepository;

@Service
@Transactional(readOnly = true)
public class UsuarioService {
    private static final int TAMANHO_PAGINA = 10;

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.encoder = encoder;
    }

    public Page<UsuarioResumo> listar(int pagina) {
        int numero = Math.clamp(pagina, 0, Integer.MAX_VALUE / TAMANHO_PAGINA);
        Sort ordem = Sort.by("nome", "codigo");
        Page<Usuario> resultado = usuarios.findAll(PageRequest.of(numero, TAMANHO_PAGINA, ordem));
        if (resultado.getTotalPages() > 0 && numero >= resultado.getTotalPages()) {
            resultado = usuarios.findAll(PageRequest.of(resultado.getTotalPages() - 1, TAMANHO_PAGINA, ordem));
        }
        return resultado.map(usuario -> new UsuarioResumo(usuario.getNome(), usuario.getLogin(),
                usuario.getEmail(), usuario.getPapeis().stream().sorted().toList(), usuario.isAtivo()));
    }

    @Transactional
    public void cadastrar(UsuarioForm form) {
        if (!Objects.equals(form.getSenha(), form.getConfirmacao())) {
            throw new RegraNegocioException("confirmacao", "As senhas devem ser iguais.");
        }
        String login = form.getLogin().strip().toLowerCase(Locale.ROOT);
        String email = form.getEmail().strip().toLowerCase(Locale.ROOT);
        if (usuarios.existsByLoginIgnoreCase(login)) {
            throw new RegraNegocioException("login", "Já existe um usuário com esse login.");
        }
        if (usuarios.existsByEmailIgnoreCase(email)) {
            throw new RegraNegocioException("email", "Já existe um usuário com esse e-mail.");
        }

        Usuario usuario = form.getPapel() == Papel.ESPECTADOR ? new Espectador() : new Usuario();
        usuario.setNome(form.getNome().strip());
        usuario.setLogin(login);
        usuario.setEmail(email);
        usuario.setSenha(encoder.encode(form.getSenha()));
        usuario.addPapel(form.getPapel());
        usuarios.saveAndFlush(usuario);
    }

    public record UsuarioResumo(String nome, String login, String email, List<Papel> papeis, boolean ativo) {}
}
