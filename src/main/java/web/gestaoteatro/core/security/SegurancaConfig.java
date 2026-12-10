package web.gestaoteatro.core.security;

import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.HEAD;
import static web.gestaoteatro.core.security.AutenticacaoUsuario.ALGORITMO;

import java.util.Map;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;

@Configuration
public class SegurancaConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new DelegatingPasswordEncoder(ALGORITMO,
                Map.of(ALGORITMO, Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8()));
    }

    @Bean
    SecurityFilterChain seguranca(HttpSecurity http) throws Exception {
        var login = new LoginUrlAuthenticationEntryPoint("/entrar");
        http.authorizeHttpRequests(regras -> regras
                .dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.FORWARD).permitAll()
                .requestMatchers("/entrar", "/css/**", "/js/**").permitAll()
                .requestMatchers("/minhas-inscricoes", "/minhas-inscricoes/**").hasRole("ESPECTADOR")
                .requestMatchers("/usuarios/**").hasRole("ADMIN")
                .requestMatchers("/relatorios/**").hasAnyRole("ADMIN", "FUNCIONARIO")
                .requestMatchers("/sessoes/nova", "/sessoes/{codigo}/editar",
                        "/sessoes/{codigo}/inscricoes/**", "/inscricoes/**").hasAnyRole("ADMIN", "FUNCIONARIO")
                .requestMatchers(GET, "/", "/sessoes", "/sessoes/{codigo}").hasAnyRole("ADMIN", "FUNCIONARIO", "ESPECTADOR")
                .requestMatchers(HEAD, "/", "/sessoes", "/sessoes/{codigo}").hasAnyRole("ADMIN", "FUNCIONARIO", "ESPECTADOR")
                .requestMatchers("/sessoes/**").hasAnyRole("ADMIN", "FUNCIONARIO")
                .anyRequest().authenticated());
        http.formLogin(form -> form.loginPage("/entrar")
                .loginProcessingUrl("/entrar").failureUrl("/entrar?erro")
                .usernameParameter("login").passwordParameter("senha")
                .defaultSuccessUrl("/sessoes", true));
        http.logout(logout -> logout.logoutUrl("/sair").logoutSuccessUrl("/entrar?saiu"));
        http.requestCache(cache -> cache.disable());
        http.exceptionHandling(excecoes -> excecoes.accessDeniedPage("/acesso-negado")
                .authenticationEntryPoint((request, response, exception) -> {
                    if ("true".equalsIgnoreCase(request.getHeader("HX-Request"))) {
                        response.setStatus(401);
                        response.setHeader("HX-Redirect", request.getContextPath() + "/entrar");
                        return;
                    }
                    login.commence(request, response, exception);
                }));
        return http.build();
    }
}
