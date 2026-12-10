import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;

class ExecutarDemo {
    private static final Path JAVA_HOME = Path.of(System.getProperty("java.home"));
    private static final Path JAR = Path.of("target", "WebGestaoTeatro.jar");

    public static void main(String[] args) {
        try {
            iniciar();
        } catch (IOException ex) {
            System.err.println(ex.getMessage());
            System.exit(1);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private static void iniciar() throws IOException, InterruptedException {
        if (!Files.isRegularFile(JAR)) {
            var maven = processo("cmd.exe", "/d", "/c", "mvn", "-DskipTests", "package");
            maven.environment().put("JAVA_HOME", JAVA_HOME.toString());
            executar(maven, "O Maven precisa estar no PATH para compilar o projeto.");
        }

        Path pastaDados = Files.createDirectories(Path.of(".data"));
        Path temporaria = Files.createTempDirectory(pastaDados, "demo-");
        Path cofre = temporaria.resolve("teatro-local.p12").toAbsolutePath();
        Path certificado = temporaria.resolve("teatro-local.cer").toAbsolutePath();
        temporaria.toFile().deleteOnExit();
        cofre.toFile().deleteOnExit();
        certificado.toFile().deleteOnExit();

        String senhaCofre = gerarSenha();
        String keytool = JAVA_HOME.resolve("bin").resolve("keytool.exe").toString();
        var gerar = processo(keytool, "-genkeypair", "-alias", "teatro", "-keyalg", "RSA", "-keysize", "2048",
                "-validity", "30", "-storetype", "PKCS12", "-keystore", cofre.toString(),
                "-storepass:env", "TEATRO_SSL_SENHA", "-dname", "CN=localhost",
                "-ext", "SAN=dns:localhost,ip:127.0.0.1", "-ext", "EKU=serverAuth");
        gerar.environment().put("TEATRO_SSL_SENHA", senhaCofre);
        executar(gerar, "Não foi possível gerar o certificado HTTPS.");

        var exportar = processo(keytool, "-exportcert", "-rfc", "-alias", "teatro", "-keystore", cofre.toString(),
                "-storepass:env", "TEATRO_SSL_SENHA", "-file", certificado.toString());
        exportar.environment().put("TEATRO_SSL_SENHA", senhaCofre);
        executar(exportar, "Não foi possível exportar o certificado público.");

        String senhaAdmin = gerarSenha();
        String java = JAVA_HOME.resolve("bin").resolve("java.exe").toString();
        var servidor = processo(java, "-jar", JAR.toString());
        servidor.environment().putAll(Map.of(
                "TEATRO_SSL_SENHA", senhaCofre,
                "TEATRO_SSL_KEY_STORE", cofre.toUri().toString(),
                "TEATRO_ADMIN_SENHA", senhaAdmin,
                "TEATRO_DEMO_ROTACIONAR", "true",
                "SPRING_PROFILES_ACTIVE", "demo",
                "SERVER_ADDRESS", "127.0.0.1",
                "SERVER_PORT", "8443"));

        System.out.println("HTTPS local em https://localhost:8443");
        System.out.println("Login admin");
        System.out.println("Senha desta execução " + senhaAdmin);
        System.out.println("Certificado público local " + certificado);
        executar(servidor, "A aplicação foi encerrada com erro.");
    }

    private static ProcessBuilder processo(String... comando) {
        return new ProcessBuilder(comando).inheritIO();
    }

    private static void executar(ProcessBuilder processo, String mensagem) throws IOException, InterruptedException {
        Process filho = processo.start();
        try {
            if (filho.waitFor() != 0) {
                throw new IOException(mensagem);
            }
        } finally {
            if (filho.isAlive()) {
                filho.destroy();
            }
        }
    }

    private static String gerarSenha() {
        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);
        return "T6!a" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
