# STATUS — Bonzidroid

**Versão 1.3 (versionCode 4) — rodada de memória e personalidade concluída em 2026-12-09.**

## APKs
- Debug: `build/BonziBuddy-debug.apk` (1.3, target 35).
- Release assinado: `build/BonziBuddy-1.3-release.apk` (chave própria).
- Chave: `android/BonziBuddy/bonzi-release.jks` + `keystore.properties` (ambos fora do git;
  **faça backup**, sem eles não há atualização do app publicado).
- Anterior: `build/BonziBuddy-1.1-debug.apk`.

## Concluído
- [x] Fase 0: auditoria, build reproduzível, ROADMAP.md
- [x] Fase 1: 2 personagens, 4 skins, 4 fundos, prévia, persistência
- [x] Fase 2: endereço, voltar/avançar, favoritos, histórico, até 6 abas, página inicial, privacidade
- [x] Fase 3: Damas na Praia, Paciência do Bonzi (Klondike), Quebra-cabeça; offline
- [x] 1.3: memória local (nome, preferências, histórico), humor/personalidade, 100+ conteúdos
      sem repetição, comandos de memória, Tchau com TTS completo, IA das damas cancelável,
      estado de tela persistido, `allowBackup=false`
- [x] 1.3: lembrete diário opcional (notificação + reagendamento no boot), animação de presença,
      piscar/boca falando, entrada por voz offline quando disponível, ícone adaptativo,
      targetSdk 35 + insets, release assinado, sons sintetizados e expressões (rir/acenar/dormir)

## Testes executados
- Unitários: 33, todos passam (Chat, Persona, Bag, conteúdo, memória textual, damas, paciência,
  quebra-cabeça, endereço, listas).
- Execução direta com JUnit em `~/…/bonzicheck2`: **OK (33 tests)**.
- `./gradlew testDebugUnitTest` falha no runner (`ClassNotFoundException`) por causa do caminho
  com acento/espaço (`Projeto Padrão`); o build `assembleDebug` conclui normalmente.
- Lint vital do release: passou (`lintVitalRelease`).

## Não testado
- Aparelho físico; Android 7 a 13; áudio da voz (emulador sem som e sem hipervisor nesta máquina).
- Partidas inteiras de damas e paciência pela tela (regras cobertas por testes unitários).
- Memória em banco após morte de processo (testada por leitura, não instrumentada).

## Pendências conhecidas
- Projeto consolidado na raiz; a v1.1 foi preservada em `../Bonzidroid_legacy_v1.1`.
- Falas antigas sem acento em telas secundárias; navegador sem downloads.
- Tela pequena/tablet não verificadas; teste do microfone em aparelho real pendente.

## Bloco 4 (1.7) — concluído em 2026-12-09

- Integrações: "Bonzi, leia isto" ao compartilhar ou selecionar texto em outros apps; atalhos no ícone.
- Inteligência: memória local em SQLite (nome, gostos, anotações, últimas 200 falas), humor,
  lembretes e lembrete diário, contas, data e respostas da Wikipédia; sorteio sem repetição recente.
- Otimização: release com R8 e recursos enxutos; memória de 202 para 136 MB no emulador.
- Distribuição: versão 1.7; instala por cima da 1.6. Sem backup automático na nuvem.
- Testes: 41 unitários e 4.000 toques aleatórios no emulador sem queda. Não testado em aparelho físico.
