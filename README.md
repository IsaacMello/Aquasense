<p align="center">
  <img src="src/main/resources/static/img/logo.png" alt="AquaSense" width="640">
</p>

<h1 align="center">AquaSense</h1>

<p align="center">
  Monitoramento da qualidade da água em viveiros de tilápia.<br>
  Trabalho de Conclusão de Curso — Sistemas de Informação
</p>

<p align="center">
  <strong>Instituto Federal de Alagoas — Campus Maceió</strong>
</p>

---

## Autoria

| | |
| --- | --- |
| Alunos | Isaac Fernando Mello Silva |
| | José Vanderley Pereira da Silva Filho |
| Curso | Sistemas de Informação |
| Campus | Maceió — IFAL |
| Orientador | Dr. Tárcio Bezerra |

O AquaSense é o sistema web desenvolvido neste TCC para o piscicultor acompanhar o viveiro sem depender só da visita no barranco. Um nó no tanque mede a água; o gateway grava a leitura; o sistema calcula um índice, mostra o mapa, o histórico e o alerta.

## O que o sistema acompanha

Cada leitura chega na tabela `leitura`, no fuso `America/Maceio`. O aplicativo não grava o sensor: ele lê o que o gateway já inseriu.

| Campo | Medida |
| --- | --- |
| `wt` | Temperatura da água (°C) |
| `ph` | pH |
| `tds` | Sólidos dissolvidos |
| `tu` | Turbidez |
| `rn` | Chuva (FC-37; valor baixo indica chuva) |
| `at` | Temperatura do ar (°C), só exibida |
| `ah` | Umidade do ar (%), só exibida |

Temperatura e umidade do ar entram na tela. Não entram no índice.

## Índice de qualidade

A leitura começa em 100. Cada desvio tira pontos. O piso é 0.

| Condição | Penalidade |
| --- | --- |
| pH fora de 6,5–8,5 | −30 |
| Temperatura da água acima de 32 °C | −20 |
| Temperatura da água abaixo de 22 °C | −15 |
| Turbidez acima de 50 | −15 |
| TDS acima de 800 | −20 |
| Chuva (`rn` abaixo de 500) | −5 |

No mapa, a cor sai desse índice. Sem leitura nova há mais de 30 minutos, o viveiro fica offline.

| Índice | Situação |
| --- | --- |
| 81–100 | Excelente |
| 61–80 | Atenção |
| 41–60 | Alerta |
| 0–40 | Crítico |
| — | Offline (sem envio há mais de 30 min) |
| — | Sem dados |

## O que a interface entrega

- **Mapa** dos viveiros, com a cor da última leitura.
- **Tempo real**, com gráficos e atualização por WebSocket.
- **Alertas** quando pH, temperatura, turbidez, TDS ou chuva saem da faixa.
- **Viveiros, piscicultores e usuários**, com papéis de administrador e piscicultor.
- **Relatórios** em PDF, CSV e Excel.
- **Conta** do usuário, com troca de senha.

Há também uma estimativa linear da temperatura da água a partir das últimas leituras do nó. O sistema não aciona bomba, aerador nem alimentador. Não mede oxigênio dissolvido, amônia nem peso do lote.

## Como o código está organizado

Aplicação Spring Boot 3, Java 17, Thymeleaf, Spring Security e MySQL 8.

```
src/main/java/com/aquasense
├── config          segurança, fuso e carga inicial
├── controller      telas e API
├── model           leitura, tanque, usuário, alerta
├── repository
└── service         índice, alertas, consulta, relatório, previsão
```

A série do sensor fica em `leitura` (`schema-leitura.sql`). O banco local sobe pelo `docker-compose.yml`. A senha do MySQL vem de `MYSQL_PASSWORD`. Usuários de demonstração só são criados se `AQUASENSE_ADMIN_PASSWORD` e `AQUASENSE_PISCICULTOR_PASSWORD` estiverem definidas; quem já existe no banco não é regravado.

## Execução local

Requisitos: JDK 17, Maven e Docker.

```bash
mvn clean package -DskipTests
docker compose up --build
```

A aplicação escuta a porta 8080. O MySQL do compose fica publicado em `3307` no host, para o gateway gravar na mesma tabela que o sistema lê.

## Licença de uso acadêmico

Código do TCC de Isaac Fernando Mello Silva e José Vanderley Pereira da Silva Filho, sob orientação do Dr. Tárcio Bezerra, no curso de Sistemas de Informação do IFAL Campus Maceió.
