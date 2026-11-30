package web.gestaoteatro.core.security;

import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import web.gestaoteatro.common.enums.Papel;
import web.gestaoteatro.usuario.dto.UsuarioForm;
import web.gestaoteatro.usuario.repository.UsuarioRepository;
import web.gestaoteatro.usuario.service.UsuarioService;

@Component
@Profile("!test")
public class AdministradorInicial implements CommandLineRunner {
    private final UsuarioRepository usuarios;
    private final UsuarioService service;
    private final Validator validator;
    private final String senha;

    public AdministradorInicial(UsuarioRepository usuarios, UsuarioService service, Validator validator,
            @Value("${TEATRO_ADMIN_SENHA:}") String senha) {
        this.usuarios = usuarios;
        this.service = service;
        this.validator = validator;
        this.senha = senha;
    }

    @Override
    public void run(String... args) {
        if (usuarios.existsByAtivoTrueAndPapeisContains(Papel.ADMIN)) {
            return;
        }
        var admin = new UsuarioForm();
        admin.setNome("Administrador do teatro");
        admin.setLogin("admin");
        admin.setEmail("admin@teatro.example.invalid");
        admin.setSenha(senha);
        admin.setConfirmacao(senha);
        admin.setPapel(Papel.ADMIN);
        if (!validator.validate(admin).isEmpty()) {
            throw new IllegalStateException("Defina TEATRO_ADMIN_SENHA para criar o primeiro administrador. "
                    + "Use de 10 a 64 caracteres, com maiúscula, minúscula, número e símbolo.");
        }
        service.cadastrar(admin);
    }
}
