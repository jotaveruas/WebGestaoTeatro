# Etapa 8 - Apresentação do Trabalho Final de DAW I

**WebGestaoTeatro — 18/12/2026**

## Preparar a demonstração

- No Windows, instale o JDK 26 e deixe o Maven disponível no PATH.
- Na raiz do projeto, execute `mvn test` e `mvn -DskipTests package`. Inicie a aplicação com `executar-demo.cmd`.
- Acesse `https://localhost:8443` e entre como `admin` com a senha gerada nessa execução. O perfil de demonstração usa HTTPS local e salva os dados em `.data/teatro.mv.db` pelo H2. O Flyway aplica as migrações. Ao reiniciar pelo script, apenas a senha do login `admin` é renovada. As demais contas mantêm suas senhas. Para fazer uma cópia de segurança, encerre o sistema antes de copiar o arquivo. O perfil `postgres` continua disponível para PostgreSQL.

## Demonstrar o sistema funcionando

1. **Sessões.** Cadastre uma sessão futura, consulte os detalhes e edite o local ou valor. Mostre a busca, o filtro por data e a paginação. Use uma sessão sem inscrições para demonstrar a exclusão com confirmação.
2. **Inscrições.** Use uma sessão futura com capacidade para uma pessoa. Inscreva um espectador de exemplo, confirme a inscrição e tente cadastrar outro para mostrar o bloqueio por lotação. Cancele a reserva e mostre a vaga liberada. Faça uma nova inscrição para o relatório.
3. **Segurança.** Como administrador, crie contas de funcionário e de espectador. Faça login com cada conta. O funcionário gerencia sessões e inscrições e baixa o relatório. Como espectador, abra outra sessão futura com vagas, clique em **Inscrever-me** e confira a reserva pendente em **Minhas inscrições**. Clique em **Baixar relatório PDF** para mostrar apenas as inscrições da conta conectada. Confirme pela conta de funcionário e volte à conta do espectador para conferir a mudança. O cadastro de usuários fica disponível para o administrador.
4. **Relatório.** Como administrador ou funcionário, abra **Relatório PDF**. Mostre os dados da sessão e a inscrição correspondente no sub-relatório, com a situação e o valor reservado.

## Mostrar o código ao professor

- Percorra o modelo `Peca → Sessao → Inscricao` e o vínculo de `Inscricao` com `Espectador`. Abra um repositório JPA e as migrações em `src/main/resources/db/migration`.
- Mostre como o controlador de sessões chama o serviço, valida o formulário e retorna as telas Thymeleaf. Aponte onde o htmx atualiza a lista.
- Mostre no serviço de inscrições o controle de vagas e, na configuração de segurança, as regras por papel.
- Abra `SessoesInscricoes.jrxml` e `InscricoesPorSessao.jrxml` em `src/main/resources/relatorios`. Mostre como o código da sessão seleciona os registros do sub-relatório.
