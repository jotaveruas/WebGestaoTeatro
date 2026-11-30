package web.gestaoteatro.usuario.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import web.gestaoteatro.common.enums.Papel;
import web.gestaoteatro.core.validation.StrongPassword;

public class UsuarioForm {
    @NotBlank(message = "Informe o nome.")
    @Size(max = 120, message = "O nome pode ter até 120 caracteres.")
    private String nome;

    @NotBlank(message = "Informe o login.")
    @Pattern(regexp = "[a-zA-Z0-9._-]{3,60}", message = "Use de 3 a 60 letras, números, pontos, hífens ou sublinhados.")
    private String login;

    @NotBlank(message = "Informe o e-mail.")
    @Email(message = "Informe um e-mail válido.")
    @Size(max = 254, message = "O e-mail pode ter até 254 caracteres.")
    private String email;

    @NotBlank(message = "Informe a senha.")
    @StrongPassword(minSize = 10, maxSize = 64, uppercase = 1, lowercase = 1, digits = 1, special = 1)
    private String senha;

    @NotBlank(message = "Confirme a senha.")
    @Size(max = 64, message = "A confirmação pode ter até 64 caracteres.")
    private String confirmacao;

    @NotNull(message = "Selecione um papel.")
    private Papel papel;

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getSenha() { return senha; }
    public void setSenha(String senha) { this.senha = senha; }
    public String getConfirmacao() { return confirmacao; }
    public void setConfirmacao(String confirmacao) { this.confirmacao = confirmacao; }
    public Papel getPapel() { return papel; }
    public void setPapel(Papel papel) { this.papel = papel; }
}
