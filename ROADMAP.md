# ROADMAP — Bonzidroid

Regras: um bloco por vez, e o próximo só começa com autorização explícita.
Fidelidade ao BonziBuddy clássico tem prioridade sobre qualquer redesign. Sem jogos extras.

| Bloco | Conteúdo | Situação |
|---|---|---|
| 1 | Fase 0 auditoria · Fase 1 skins · Fase 2 navegador · Fase 3 Checkers, Solitaire e Jigsaw | Concluído (ver limites em STATUS.md) |
| 1.5 | Memória local, humor, 100+ conteúdos sem repetição, comandos de memória, correções de voz e damas | Concluído em 2026-12-09 |
| 1.6 | Speedup, atualizações, ícone original, arte dos jogos, poses extras, modelo de voz | Concluído em 2026-12-09 |
| 1.7 | Brain (contas, data, lembretes, listas, Wikipédia, busca), leitura de texto, atalhos, R8 | Concluído em 2026-12-09 |
| 2 | Expressões extras (surpresa/tristeza), notificações contextuais | Próximo |
| 3 | Notificações, histórico exportável, temas e personalização | Não iniciado |
| 4 | STT offline, widget, distribuição | Não iniciado |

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
- Conteúdo ampliado (65 piadas, 48 fatos, 11 músicas, 9 histórias, 14 sortes, 11 saudações,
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
