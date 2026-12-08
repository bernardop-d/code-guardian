# Code Guardian

Orquestrador de **agentes de engenharia**: um sistema multi-agente que (1) revisa
Pull Requests nos _quality gates_ e (2) investiga e corrige incidentes leves/medianos
— com os dois fluxos conectados num ciclo fechado.

Projeto pessoal de estudo e portfólio. Usa **dados sintéticos** — nunca dados reais
de nenhuma empresa.

## Por que multi-agente?

Em vez de um único agente "faz-tudo" com dezenas de ferramentas, o sistema usa
**especialistas focados**: cada agente tem uma identidade enxuta e poucas ferramentas.
Isso reduz o espaço de decisão a cada passo do loop e melhora a qualidade das decisões
— o mesmo motivo pelo qual um hospital tem especialistas em vez de um único super-clínico.

## O que é um "agente" aqui

Um agente é um **loop** onde o modelo decide o próximo passo a cada rodada, usando
**ferramentas** (ações que o nosso código executa quando o modelo pede). Isso é
diferente de uma chamada de API única: o modelo devolve um _pedido de tool call_,
o nosso código executa, devolve o resultado, e o loop continua.

## Arquitetura (visão geral)

```
Gatilho (PR / Incidente)
        │
   Orquestrador  (roteia, dispara, agrega)
        ├── Fluxo PR (paralelo):  Segurança · Estilo · Testes  → Veredito (fan-in)
        └── Fluxo Incidente (seq.): Logs · Métricas · Mudanças · Causa-raiz · Corretor
        │
   Gate human-in-the-loop  (antes de qualquer escrita: merge / aplicar patch)
        │
   Relatório + trilha de auditoria
```

O **Corretor** é o único agente que escreve código; por isso ele nunca aplica nada
direto — abre um PR que passa pelo próprio Quality Gate e espera aprovação humana.

## Status: Fase 0 ✅

Prova de conceito de **um** agente (Segurança) fazendo **tool-calling real** contra
o Claude. O agente não recebe o código no prompt: ele usa as ferramentas
`listChangedFiles` e `readFile` para buscar o que precisa, analisa a pasta
`samples/` e devolve um relatório de vulnerabilidades.

### Roadmap
- [x] **Fase 0** — 1 agente (Segurança) + tool-calling ponta a ponta
- [ ] **Fase 1** — 3 reviewers (Segurança, Estilo, Testes) em paralelo + agente Veredito
- [ ] **Fase 2** — gate human-in-the-loop + trilha de auditoria
- [ ] **Fase 3** — fluxo de incidente (até causa-raiz)
- [ ] **Fase 4** — agente Corretor + loop fechado (patch → PR → quality gate)
- [ ] **Fase 5** — webhook de PR (GitHub)

## Stack

- Java 21+ · Spring Boot 3.5 · Spring AI (integração OpenAI)
- OpenAI (`gpt-4o` por padrão nesta fase)

> O Spring AI abstrai o provedor: trocar OpenAI por outro (Anthropic, etc.) é só
> trocar o _starter_ no `pom.xml` e as propriedades — o código dos agentes não muda.

## Como rodar

### 1. Definir a chave da API

A chave vem da variável de ambiente `OPENAI_API_KEY` (nunca fica no código).
Use uma chave da API gerada em platform.openai.com — não a assinatura do ChatGPT.

**PowerShell (sessão atual):**
```powershell
$env:OPENAI_API_KEY = "sk-..."
```

**Permanente (usuário):**
```powershell
setx OPENAI_API_KEY "sk-..."
# feche e reabra o terminal depois do setx
```

### 2. Rodar

```powershell
.\mvnw.cmd spring-boot:run
```

O agente vai listar os arquivos de `samples/`, lê-los via tool-calling e imprimir
o relatório de segurança no console. O arquivo `samples/VulnerableService.java` tem
falhas plantadas de propósito (SQL injection, segredo hardcoded, senha em texto plano).
