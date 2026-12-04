# Etapa 7 - Relatório PDF

- Adicionado o relatório `Sessões e inscrições`, gerado pela aplicação Web em PDF.
- O relatório principal lista as sessões em ordem de data e horário.
- Cada sessão executa um sub-relatório com seus espectadores, e-mails, situações e valores reservados.
- Os modelos JRXML usam o formato do JasperReports 7.1.0 estudado nas práticas.
- O relatório utiliza a mesma conexão JDBC do sistema da aplicação.
- ADMIN e FUNCIONARIO podem baixar o PDF pelo menu principal.
- Adicionado teste que compila os dois modelos e valida a resposta PDF do endpoint.
