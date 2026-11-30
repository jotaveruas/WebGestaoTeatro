package web.gestaoteatro.support;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

public final class RequisicoesTeste {
    private RequisicoesTeste() {}

    public static MockHttpServletRequestBuilder post(String url, Object... parametros) {
        return MockMvcRequestBuilders.post(url, parametros).with(csrf());
    }
}
