# ROADMAP — Bonzidroid

Regras: um bloco por vez, e o próximo só começa com autorização explícita.
Fidelidade ao BonziBuddy clássico tem prioridade sobre qualquer redesign. Sem jogos extras.

| Bloco | Conteúdo | Situação |
|---|---|---|
| 1 | Fase 0 auditoria · Fase 1 skins · Fase 2 navegador · Fase 3 Checkers, Solitaire e Jigsaw | Concluído (ver limites em STATUS.md) |
| 1.5 | Memória local, humor, 100+ conteúdos sem repetição, comandos de memória, correções de voz e damas | Concluído em 2026-12-09 |
| 1.6 | Piscar/boca, voz offline, ícone adaptativo, target 35, release assinado | Concluído em 2026-12-09 |
| 1.7 | Sons sintetizados e expressões (rir, acenar, dormir) | Concluído em 2026-12-09 |
| 2 | Expressões extras (surpresa/tristeza), notificações contextuais | Próximo |
| 3 | Notificações, histórico exportável, temas e personalização | Não iniciado |
| 4 | Speedup, atualizações, STT offline, widget, distribuição | Não iniciado |

## Fase 0 — Auditoria

| Problema encontrado | Situação |
|---|---|
| Sem JDK/SDK e sem Gradle wrapper; `local.properties` de outra máquina | Corrigido |
| `rotationBy` acumulava: o Bonzi ia ficando torto a cada fala/dança | Corrigido |
| Comandos por `contains("oi"/"ola"/"hora")` disparavam em "coisa", "escola" | Corrigido (palavra inteira) |
| Textos em inglês misturados na tela | Corrigido |
| Atributo `package` redundante no manifest | Removido |
| Falas antigas sem acento ("voce", "musica"), que também prejudicam a pronúncia do TTS | Parcial: conteúdo principal acentuado; telas secundárias pendentes |
| `build_manual/debug.keystore` e artefatos versionados com senha pública | **Pendente**: serve só para debug, nunca para release |
| `assets/extracted/*` (12 arquivos) não abrem: são falsos positivos do carving | Confirmado e removido; relatório REA preservado |

## Fase 1 — Recursos do ActiveSkin

O cabeçalho legível do instalador lista só `ActiveSkin.ocx`, três fundos (`BG\Bg1..Bg3.bmp`) e os
personagens `Bonzi.acs` e `Peedy.acs`. Não há arquivos `.skn` separados e o conteúdo está num
formato compactado ainda não extraído. Por isso skins, fundos e personagens foram redesenhados.

## Bloco 1.5 — Alma do Bonzi

- Memória SQLite local: nome, preferências, anotações e últimas 200 mensagens.
- Humor por horário e afeto; reações a elogio/insulto; saudação personalizada.
- Conteúdo ampliado (30 piadas, 24 fatos, 10 músicas, 8 histórias, 14 sortes, 10 saudações,
  12 dicas e 5 despedidas) com sorteio sem repetição.
- Comandos: "meu nome é...", "eu gosto de...", "lembra que...", "o que você sabe sobre mim?",
  "como você está?", "esqueça tudo", "não quero piada", "obrigado".
- Correções: Tchau espera o TTS; IA das damas tem orçamento e é cancelada ao sair; estado de tela
  (painel, janela, escondido, sono e rascunho) sobrevive à recriação.

## Diferenças em relação ao original

| Original | Android | Motivo |
|---|---|---|
| Busca Lycos e portal bonzi.com | DuckDuckGo; seções do portal viram buscas | Portal extinto |
| Skins ActiveSkin, arte `.acs` | Redesenho vetorial próprio | Não extraíveis e proprietárias |
| Bonzi solto sobre o Windows | Bonzi sobre um cenário dentro do app | Sobreposição exigiria permissão especial |
| Câmera no Jigsaw | Escolha de foto da galeria | Sem pedir permissão de câmera |
| — | Dica e Espiar no Jigsaw, Desfazer e Dica na Paciência | Conveniência; não confirmadas no original |

## Bloco 4 (1.7) — concluído em 2026-12-09

- Integrações: "Bonzi, leia isto" ao compartilhar ou selecionar texto em outros apps; atalhos no ícone.
- Inteligência: memória local em SQLite (nome, gostos, anotações, últimas 200 falas), humor,
  lembretes e lembrete diário, contas, data e respostas da Wikipédia; sorteio sem repetição recente.
- Otimização: release com R8 e recursos enxutos; memória de 202 para 136 MB no emulador.
- Distribuição: versão 1.7; instala por cima da 1.6. Sem backup automático na nuvem.
- Testes: 41 unitários e 4.000 toques aleatórios no emulador sem queda. Não testado em aparelho físico.
