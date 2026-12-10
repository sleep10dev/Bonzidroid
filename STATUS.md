# STATUS — Bonzidroid

**Versão 1.7 (versionCode 8) — atualizações da pasta `Bonzidroid1.7 possivel atualização` integradas em 2026-12-09.**

## APKs
- Debug: `build/BonziBuddy-debug.apk` e `build/BonziBuddy-1.7-debug.apk` (target 35).
- Release assinado: `build/BonziBuddy-1.7-release.apk` (chave própria, `CN=BonziBuddy`).
- Chave: `android/BonziBuddy/bonzi-release.jks` + `keystore.properties` (ambos fora do git;
  **faça backup**, sem eles não há atualização do app publicado).
- Anterior: `build/BonziBuddy-1.6-debug.apk` / `BonziBuddy-1.6-release.apk`.

## Concluído
- [x] Fase 0: auditoria, build reproduzível, ROADMAP.md
- [x] Fase 1: personagens e skins (hoje 3 com Merlin), 4 skins, 4 fundos, prévia, persistência
- [x] Fase 2: endereço, voltar/avançar, favoritos, histórico, até 6 abas, página inicial, privacidade
- [x] Fase 3: Damas na Praia, Paciência do Bonzi (Klondike), Quebra-cabeça; offline
- [x] 1.3: memória local, humor/personalidade, conteúdo sem repetição, comandos de memória,
      IA das damas cancelável, estado de tela persistido, `allowBackup=false`
- [x] 1.3: lembrete diário opcional, animação de presença, piscar/boca falando, entrada por voz,
      ícone adaptativo, targetSdk 35 + insets, release assinado, sons e expressões
- [x] 1.4: motor ACS (Bonzi/Peedy/Merlin), boca sincronizada, Correio POP3/SMTP,
      voz com fallback on-device, 44 testes
- [x] 1.6: Speedup, Atualizar, ícone original, arte dos jogos, poses extras, download do modelo
      de voz, 37 piadas e 24 curiosidades novas
- [x] 1.7: `Brain` (contas, data, lembretes, listas, Wikipédia, busca), leitura de texto de outros
      apps, atalhos no ícone, R8 no release, microfone opcional, 53 testes

## Testes executados
- Unitários: 53, todos passam (Chat, Persona, Brain, Bag, conteúdo, memória textual, damas,
  paciência, quebra-cabeça, endereço, listas, ACS, correio e atualizações).
- Execução direta com JUnit a partir de `android/BonziBuddy/app`: **OK (53 tests)**.
- `./gradlew testDebugUnitTest` falha no runner (`ClassNotFoundException`) por causa do caminho
  com acento/espaço (`Projeto Padrão`); o build `assembleDebug` conclui normalmente.
- `assembleDebug`, `assembleRelease` e `lintVitalRelease`: **BUILD SUCCESSFUL**.
- R8 e `shrinkResources` ativos no release.

## Não testado
- Aparelho físico; Android 7 a 13; áudio da voz (emulador sem som e sem hipervisor nesta máquina).
- Notificações, alarmes, atalhos, leitura por `ACTION_SEND`/`ACTION_PROCESS_TEXT` e Wikipédia.
- Migração do banco `bonzi_memory.db` em um aparelho real.
- Speedup e Atualizar contra a rede real.
- Partidas inteiras de damas e paciência pela tela (regras cobertas por testes unitários).

## Pendências conhecidas
- Projeto consolidado na raiz; a v1.1 foi preservada em `../Bonzidroid_legacy_v1.1`.
- Falas antigas sem acento em telas secundárias; navegador sem downloads.
- Tela pequena/tablet não verificadas; teste do microfone, ACS e correio em aparelho real pendente.
- eSpeak NG não integrado por licença (GPLv3 x MIT); as 19 músicas nota por nota dependem dele.
  Ver `NOTICE.md`, `ANALISE_1.6.md` e `ANALISE_1.7.md`.
