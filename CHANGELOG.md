# Changelog — Bonzidroid

## 1.3 — 2026-12-09 (versionCode 4)

### Adicionado
- Memória local em SQLite: nome do usuário, fatos/preferências, anotações e últimas 200 mensagens.
- Comandos: `meu nome é...`, `pode me chamar de...`, `eu gosto de...`, `eu moro em...`,
  `lembra que...`, `o que você sabe sobre mim?`, `como você está?`, `obrigado`, `esqueça tudo`.
- Motor de humor (`Persona`) por horário, afeto e sentimento (elogio/insulto), com saudações
  personalizadas e reações próprias.
- Conteúdo ampliado para 100+ itens em pt-BR (30 piadas, 24 fatos, 10 músicas, 8 histórias,
  14 sortes, 10 saudações, 12 dicas e 5 despedidas).
- Sorteio sem repetição (`Bag`): o conteúdo só volta ao início depois de passar por todos.
- Lembrete diário opcional (`WorkManager`-free): `AlarmManager` + notificação, com canal,
  permissão `POST_NOTIFICATIONS` no Android 13+ e reagendamento após reiniciar.
- Animação de presença (respiração/balanço) que muda de ritmo conforme o humor; pausa ao sair.
- Piscar periódico e boca falando com variantes vetoriais próprias (Bonzi e Peedy).
- Entrada por voz em pt-BR: reconhecedor on-device quando existe, `EXTRA_PREFER_OFFLINE`,
  botão de microfone e pedido de permissão em tempo de execução.
- Ícone adaptativo (v26) e monocromático (v33).
- `targetSdk`/`compileSdk` 35, tratamento de insets para edge-to-edge do Android 15.
- Release assinado com chave própria (`bonzi-release.jks`, fora do git).
- Efeitos sonoros sintetizados em `AudioTrack` (pop, boing, risada, brilho, ronco), com opção
  "Sons e efeitos" em Opções.
- Expressões: rir ao contar piada, acenar na saudação/tap e dormir com olhos fechados.

### Corrigido
- "Tchau" agora espera o TTS terminar antes de fechar a tela.
- Busca da IA das damas tem orçamento de nós, checa interrupção e é cancelada ao sair da partida.
- Estado de tela (painel, janela, escondido, sono e rascunho) sobrevive à recriação.
- `Chat` não confunde "histórico" com "história", entende negação ("não quero piada") e
  reconhece sinônimos.
- Compartilhamento envia a fala atual do Bonzi, não um texto fixo.
- Aviso no Android quando a voz pt-BR não está instalada.
- `allowBackup=false` para não exportar histórico/preferências.
- Permissões novas: `POST_NOTIFICATIONS` e `RECEIVE_BOOT_COMPLETED` (apenas para o lembrete).

### Qualidade
- 33 testes unitários (novos: `PersonaTest`, `BagTest`, `MemoryTextTest`, `ContentTest`).
- `local.properties` e `org.gradle.java.home` configurados para build local; `assembleDebug` OK.
