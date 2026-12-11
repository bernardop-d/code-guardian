# Sentinela

Um sistema de agentes que revisa Pull Requests e investiga incidentes. A ideia
central e ter varios agentes especializados trabalhando juntos, em vez de um unico
modelo tentando dar conta de tudo.

E um projeto de estudo. Uso so arquivos de exemplo, nada de dado real de empresa.

## A ideia

Em vez de jogar o codigo inteiro num prompt gigante e pedir "acha os problemas",
cada agente cuida de uma coisa so: um olha seguranca, outro estilo, outro testes.
Cada um tem um prompt curto e poucas ferramentas. Na pratica isso da uma resposta
melhor do que um agente faz-tudo, porque a cada passo ele tem menos opcoes e um
objetivo claro.

Um agente aqui nao e so uma chamada de API. Ele roda num loop: o modelo pede uma
ferramenta (listar arquivos, ler um arquivo), o meu codigo executa, devolve o
resultado, e ele continua ate terminar. Quem executa as acoes e o codigo, nao o
modelo. O modelo so pede.

E isso nao fica so na teoria: empacotei o quality gate numa GitHub Action, entao
essa orquestracao de agentes roda de verdade nos PRs de qualquer repo, comentando
o veredito e virando status check com uma linha no workflow.

## Como foi montado

```
Fluxo de PR (reviewers em paralelo):

    PR --> [seguranca] [estilo] [testes] --> veredito --> aprovacao humana --> merge

Fluxo de incidente (agentes em cadeia):

    alerta --> logs --> metricas --> deploys --> causa raiz
                                                     |
                      leve/mediano:  corretor propoe o fix --> quality gate --> aprovacao --> aplica
                      grave:         escala pra um humano

    (nada que escreve roda sem aprovacao; cada passo vai pra uma trilha de auditoria)
```

Fluxo de PR:

1. Chega um PR.
2. Um orquestrador dispara os tres reviewers (seguranca, estilo, testes) em paralelo.
3. Cada um le os arquivos e devolve o que achou.
4. Um agente de veredito junta os tres relatorios e decide: passa ou trava.
5. Se passar, o merge so acontece depois que alguem aprova. Nada que escreve roda
   sozinho.

Tudo que acontece vai pra um log de auditoria, com um id por execucao, pra conseguir
rastrear depois qual agente decidiu o que.

Tem tambem um fluxo de incidente: outros agentes investigam (log, metricas, deploys
recentes) ate chegar numa causa raiz. Se o problema for leve ou mediano e a confianca
for boa, um agente corretor propoe o conserto e manda ele de volta pro mesmo quality
gate. Se passar na revisao, aplicar ainda depende de alguem aprovar. Se for grave, ele
nem tenta corrigir sozinho: escala pra um humano.

O orquestrador e codigo normal, nao um agente. O gatilho ja diz qual fluxo e, entao
nao faz sentido gastar um modelo so pra decidir isso.

## O que ja ta pronto

- [x] Um agente de seguranca com tool calling funcionando ponta a ponta
- [x] Os tres reviewers rodando em paralelo + o agente de veredito
- [x] Aprovacao humana antes de qualquer escrita e log de auditoria
- [x] Fluxo de incidente (logs, metricas, mudancas recentes, causa raiz)
- [x] Um agente que corrige incidentes simples e abre um PR (que volta pro quality gate)
- [x] Webhook: recebe eventos de PR do GitHub, revisa e comenta o veredito
- [x] GitHub Action reutilizavel: outro repo usa com uma linha, vira status check no PR

## Stack

Java, Spring Boot e Spring AI, usando a OpenAI (gpt-4o por enquanto). Da pra trocar
de provedor so mexendo numa dependencia e nas configuracoes, sem encostar no codigo
dos agentes. Maven pelo wrapper, entao nem precisa ter o Maven instalado.

Pra rodar nos PRs, empacotei como uma GitHub Action (composite action) que baixa o
jar publicado como Release, entao o CI nem recompila a Sentinela a cada PR.

## Rodando

Tem tres jeitos de rodar: como GitHub Action nos PRs de um repositorio (o mais
facil, nao instala nada na sua maquina; veja "Como usar no seu repo" mais abaixo),
como servidor local esperando o webhook do GitHub, ou as demos locais sobre os
arquivos de exemplo. Esta secao cobre os dois ultimos.

Primeiro a chave da OpenAI numa variavel de ambiente (tem que ser a chave de API do
platform.openai.com, nao a assinatura do ChatGPT):

```powershell
$env:OPENAI_API_KEY = "sk-..."
```

Com a chave setada, sobe como servidor:

```powershell
.\mvnw.cmd spring-boot:run
```

Isso levanta um servidor na porta 8080 com o endpoint `POST /webhook/github`, pronto
pra receber eventos de Pull Request do GitHub. Pra ele revisar de verdade e comentar
no PR, configure tambem:

```powershell
$env:GITHUB_TOKEN = "..."           # token com acesso ao repositorio
$env:GITHUB_WEBHOOK_SECRET = "..."  # mesmo segredo do webhook no GitHub (opcional, recomendado)
```

Sem o GITHUB_TOKEN ele ainda recebe o evento e registra na auditoria, mas nao busca os
arquivos nem comenta. Pra testar localmente da pra expor a porta com o ngrok e apontar
o webhook do repositorio pra URL /webhook/github.

### Demos locais (sem GitHub)

Quality gate sobre os arquivos de exemplo em samples/ (tem um la com problemas de
proposito: SQL injection, senha em texto plano, chave hardcoded):

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--codeguardian.demo=pr"
```

Pra rodar a investigacao de incidente (os agentes em cadeia lendo os dados de exemplo
em samples-incident/):

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--codeguardian.demo=incident"
```

Aqui os agentes rodam em sequencia, nao em paralelo: cada um depende do que o anterior
achou (o de metricas usa o que o log mostrou, e assim por diante). No fim, se o
incidente for leve/mediano, o corretor gera o conserto e manda pro quality gate. Pra
simular a aprovacao e ver a correcao sendo "aplicada":

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--codeguardian.demo=incident" "-Dspring-boot.run.jvmArguments=-Dcodeguardian.human.auto-approve=true"
```

## Como usar no seu repo

A Sentinela tambem e uma GitHub Action, entao da pra ela revisar os PRs de outro
repositorio sem precisar rodar nada na sua maquina. Crie um arquivo em
`.github/workflows/sentinela.yml` no repo que voce quer proteger:

```yaml
name: Sentinela
on:
  pull_request:
    types: [opened, reopened, synchronize]
permissions:
  contents: read
  pull-requests: write
jobs:
  quality-gate:
    runs-on: ubuntu-latest
    steps:
      - uses: bernardop-d/sentinela@v1
        with:
          openai-api-key: ${{ secrets.OPENAI_API_KEY }}
```

Nao precisa de `actions/checkout`: a Sentinela le os arquivos do PR pela API do
GitHub, nao do disco. Depois adicione a chave em Settings, Secrets and variables,
Actions, com o nome `OPENAI_API_KEY`. O token que comenta no PR ja vem do proprio
GitHub (o `github.token`), por isso o bloco `permissions` precisa de
`pull-requests: write`. A cada PR a action baixa a Sentinela ja compilada da
Release da versao (e, se nao achar, compila na hora), roda os tres reviewers mais
o veredito e comenta o resultado; se achar algo critico de seguranca, ela sai com
erro e o status check fica vermelho.

Pra usar outro provedor em vez da OpenAI, passe `llm-provider: anthropic` e
`anthropic-api-key: ${{ secrets.ANTHROPIC_API_KEY }}`.

Vale lembrar o custo: cada PR dispara algumas chamadas ao modelo (uma por reviewer
mais o veredito), entao da um gasto real que cresce com o tamanho do diff. E o
conteudo dos arquivos alterados vai pro provedor de LLM, coisa pra pensar se o
codigo for sensivel.

## Licenca

MIT. Da pra usar o codigo a vontade; veja o arquivo LICENSE.
