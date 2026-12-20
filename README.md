# AquaSense

Este é o código do sistema web do nosso TCC, *IoT de baixo custo para monitoramento de viveiro de tilápia: viabilidade e custo*, do Bacharelado em Sistemas de Informação do Instituto Federal de Alagoas, Campus Maceió, 2026.

Somos Isaac Fernando Mello Silva e José Vanderley Pereira da Silva Filho. O orientador é o Dr. Tarcio Rodrigues Bezerra.

## O que é o sistema

Desenvolvemos o AquaSense para o piscicultor acompanhar a água do viveiro de tilápia sem precisar ir até lá a toda hora para medir.

Um nó no tanque mede a água e grava a leitura no MySQL, por Wi-Fi ou, no último ciclo de campo, por LoRa. O sistema web não escreve o que veio do sensor: ele lê o que já foi inserido, calcula um índice de qualidade e mostra o mapa, o histórico e os alertas. Os horários ficam no fuso `America/Maceio`. A consulta da tabela `leitura` roda a cada 2 segundos e a tela é atualizada por WebSocket.

A série usada no trabalho é a do nó N1, num viveiro em Branquinha-AL, entre 2020 e 2024. A plataforma foi feita depois desses ciclos e aplicada à base que já estava no banco. Em produção ela ficou em `https://aquasense.dockcloud.com.br`, com login.

O sistema não liga bomba, aerador nem alimentador. Também não mede oxigênio dissolvido, amônia, biomassa, ração nem mortalidade.

## Hardware

No nó usamos um NodeMCU ESP8266 com um conversor ADS1115 de 16 bits. Nesse conversor entram o módulo de pH (PH4502C e eletrodo), o sensor de TDS, o de turbidez e o sensor de chuva FC-37. A temperatura da água vem do DS18B20, no barramento 1-Wire. A rádio é um módulo LoRa RA-02 (SX1278) em 433 MHz. Quando há Wi-Fi, o próprio ESP8266 também envia a leitura. A alimentação de campo é um painel solar, um regulador de 5 V e um power bank de 10.000 mAh.

No ciclo 4, o receptor LoRa foi outro RA-02 ligado a um segundo NodeMCU ESP8266, perto da rede, e dali a leitura seguia para o banco.

O firmware do nó está neste repositório em duas pastas. Em `firmware/aquasense_node_wifi/` o ESP8266 envia a leitura direto por Wi-Fi para o MySQL; as credenciais ficam em `config.h`, montado a partir de `config.example.h`. Em `firmware/aquasense_node_lora/` o nó transmite por LoRa em 433 MHz. O código do receptor LoRa não está neste repositório. O restante guarda a aplicação web e o esquema da tabela.

A turbidez que o sistema exibe é uma estimativa em NTU. O firmware lê a tensão no ADS1115 e interpola entre 4,0 V (0 NTU) e 1,0 V (100 NTU), com o resultado limitado ao intervalo de 0 a 300 NTU. Não é a leitura de um turbidímetro calibrado.

## Leituras

Cada linha em `leitura` que a interface usa traz estes campos:

| Campo | Medida |
| --- | --- |
| `wt` | Temperatura da água (°C), DS18B20 |
| `ph` | pH |
| `tds` | Sólidos dissolvidos |
| `tu` | Turbidez (NTU estimado) |
| `rn` | Chuva (FC-37; valor baixo indica chuva) |

O payload gravado pelo nó é `{id, ts, wt, ph, tds, tu, rn}`, com `ts` em segundos Unix. O esquema da tabela está em `src/main/resources/schema-leitura.sql`. O viveiro se liga à leitura por `Tanque.codigoNo`, que é o `id` do nó.

## Índice de qualidade

A leitura começa com 100 pontos. Cada desvio tira pontos, e o piso é 0. Os descontos e os cortes das faixas são critério nosso; não saíram de um índice publicado.

| Condição | Penalidade |
| --- | --- |
| pH fora de 6,5–8,5 | −30 |
| Temperatura da água acima de 32 °C | −20 |
| Temperatura da água abaixo de 22 °C | −15 |
| Turbidez acima de 50 NTU (estimado) | −15 |
| TDS acima de 500 | −20 |
| Chuva (`rn` abaixo de 500) | −5 |

No mapa, a cor sai desse índice: de 81 a 100 é Boa, de 61 a 80 é Atenção, de 41 a 60 é Alerta e de 0 a 40 é Crítico. Se não chega leitura nova há mais de 30 minutos, o viveiro aparece como Offline. Se nunca houve leitura, aparece como Sem dados.

O alerta de pH e o de temperatura alta são tratados como críticos. Temperatura baixa, turbidez, TDS e chuva entram como alerta. O corte de turbidez é heurístico.

Há ainda uma estimativa linear da temperatura da água, feita a partir das últimas leituras daquele nó, com aviso se a reta passar de 32 °C nos próximos ciclos. Essa previsão está no código e não foi avaliada nos ciclos do trabalho.

## Custo

A estação e o receptor, a preços de 2026, somam R$ 497,84 na lista de materiais. Esse valor é cerca de 5,6% do menor preço de lista comercial consultado no TCC (R$ 8.935), sem mão de obra e sem oxigênio dissolvido. Com o servidor virtual e as trocas de componentes que de fato ocorreram, o custo total de propriedade ficou em R$ 1.525,04 em um ano e R$ 4.293,92 em três anos.

## Interface

Temos um mapa dos viveiros (Leaflet), com a cor da última leitura, uma tela em tempo real com gráficos (Chart.js) e uma lista de alertas quando pH, temperatura da água, turbidez, TDS ou chuva saem da faixa. Também cadastramos viveiros, piscicultores e usuários. Os papéis são administrador e piscicultor: o administrador vê o conjunto; o piscicultor só vê os próprios tanques. Os relatórios saem em PDF, CSV e Excel. O usuário troca a própria senha na tela de conta.

## Como rodar

É preciso ter JDK 17, Maven e Docker.

Não há senha gravada no código. O que o ambiente precisa definir:

| Variável | Uso |
| --- | --- |
| `MYSQL_DATABASE` | Nome do banco no `docker-compose.yml` |
| `MYSQL_USER` | Usuário do MySQL. A aplicação também aceita `SPRING_DATASOURCE_USERNAME` |
| `MYSQL_PASSWORD` | Senha desse usuário. A aplicação também aceita `SPRING_DATASOURCE_PASSWORD` |
| `MYSQL_ROOT_PASSWORD` | Senha de root do MySQL, usada pelo compose e pelo healthcheck |
| `MYSQL_PORT` | Porta do MySQL no host. Se ficar vazia, o compose usa 3307 |
| `AQUASENSE_ADMIN_PASSWORD` | Senha do usuário de demonstração `admin`, só se ele ainda não existir |
| `AQUASENSE_PISCICULTOR_PASSWORD` | Senha do usuário de demonstração `joao`, só se ele ainda não existir |
| `AQUASENSE_PISCICULTOR_SENHA_INICIAL` | Senha usada quando um piscicultor novo é salvo sem senha no formulário. Se a variável não existir e o campo vier vazio, o cadastro é recusado |

Quem já existe no banco não é regravado. Não há um `.env.example` neste repositório; defina as variáveis no ambiente ou num arquivo `.env` ao lado do compose. O `.env` está no `.gitignore` e não deve ir para o Git.

Com as variáveis definidas:

```bash
mvn clean package -DskipTests
docker compose up --build
```

O Dockerfile usa o jar gerado em `target/aquasense-0.0.1-SNAPSHOT.jar`. A aplicação escuta a porta 8080 dentro do container. No compose atual essa porta não é publicada no host, e o serviço da aplicação também está ligado a uma rede Docker externa chamada `rede-proxy`. Se essa rede não existir, o compose não sobe até ela ser criada ou até esse trecho ser retirado do arquivo.

O MySQL do compose fica na porta 3307 do host, para o nó ou o receptor gravar na mesma tabela `leitura` que o sistema lê. No TCC, essa exposição do banco na internet ficou registrada como risco: o nó gravava direto no MySQL, com credencial no firmware.

## Organização do código

A aplicação é Spring Boot 3.5 (3.5.14 neste repositório), Java 17, Thymeleaf, Spring Security e MySQL 8.

```
src/main/java/com/aquasense
├── config          segurança, fuso e carga inicial
├── controller      telas e API
├── model           leitura, tanque, usuário, alerta
├── repository
└── service         índice, alertas, consulta, relatório, previsão
```

As telas ficam em `src/main/resources/templates` e o JavaScript do painel em `src/main/resources/static/js`.

O firmware do nó com envio por Wi-Fi está em `firmware/aquasense_node_wifi/`. O firmware do nó com transmissão LoRa está em `firmware/aquasense_node_lora/`.

## Limitações

A avaliação do TCC usou um único nó e um único viveiro, sem grupo controle e sem comparação com instrumento de referência. A calibração dos sensores analógicos entre 2021 e 2024 não foi documentada. O pH da série teve variabilidade quase nula, então a ausência de alerta de pH não mostra que o pH do viveiro estava estável.

A chuva do FC-37 indica que choveu (`rn` baixo), não a lâmina em milímetros. A taxa de entrega dos pacotes não foi calculada, porque o banco só guarda o que chegou, e a autonomia do painel solar não foi medida. A plataforma não operou ao vivo durante os ciclos: os alertas foram conferidos depois, sobre a série já gravada, e não foram validados em uso. A previsão de temperatura também não foi avaliada nesses ciclos.

## Uso do código

Este código faz parte do TCC de Isaac Fernando Mello Silva e José Vanderley Pereira da Silva Filho, sob orientação do Dr. Tarcio Rodrigues Bezerra, no Bacharelado em Sistemas de Informação do IFAL Campus Maceió, em 2026.
