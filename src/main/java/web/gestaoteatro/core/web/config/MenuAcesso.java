package web.gestaoteatro.core.web.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class MenuAcesso {
    @ModelAttribute("admin")
    public boolean admin(HttpServletRequest request) {
        return request.isUserInRole("ADMIN");
    }

    @ModelAttribute("operador")
    public boolean operador(HttpServletRequest request) {
        return admin(request) || request.isUserInRole("FUNCIONARIO");
    }

    @ModelAttribute("perfilEspectador")
    public boolean perfilEspectador(HttpServletRequest request) {
        return request.isUserInRole("ESPECTADOR");
    }

    @ModelAttribute("loginAtual")
    public String loginAtual(HttpServletRequest request) {
        return request.getRemoteUser();
    }
}
