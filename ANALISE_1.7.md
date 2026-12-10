# Análise da pasta `Bonzidroid1.7 possivel atualização`

Data: 2026-12-09. Pasta analisada:
`C:\Users\User\Documents\Projeto Padrão\Bonzidroid\Bonzidroid1.7 possivel atualização`.

## O que a pasta é

Uma cópia paralela completa do projeto (141 MB), com código, `assets`, `jniLibs`, testes, APK
pronto, `overlay.bin` e mídia extraída do instalador. Ela parte da base da 1.6 e adiciona o
"Bloco 4 (1.7)": integrações, inteligência, otimização e distribuição.

## Funcionalidades novas e decisão

| Recurso da 1.7 | Já existia? | Decisão |
|---|---|---|
| `Brain`: contas, data, lembretes com hora, memória em listas | Não (só `Chat`/`Memory` simples) | **Integrado**, adaptado à memória atual |
| `Wiki`: respostas da Wikipédia em pt-BR | Não | **Integrado** |
| Busca por voz/texto "pesquisa ..." | Parcial (navegador) | **Integrado** |
| Lembretes avulsos com `AlarmManager` e notificação | Só lembrete diário às 9h | **Integrado**, mantendo o diário |
| "Bonzi, leia isto" (`ACTION_SEND` / `ACTION_PROCESS_TEXT`) | Não | **Integrado** |
| Atalhos no ícone (piada, cantar, curiosidade) | Não | **Integrado** |
| R8 + recursos enxutos no release | Não | **Integrado** |
| `singleTop` + `onNewIntent` | Não | **Integrado** |
| Microfone opcional (`uses-feature required=false`) | Não | **Integrado** |
| `Memory` própria da 1.7 (SQLite novo) | Memória da 1.3/1.4 | **Não substituída**: estendi a atual sem perder dados |
| eSpeak NG, `Song`, `musicas.txt`, `jniLibs` | Bloqueado desde a 1.6 | **Não integrado** (GPLv3) |
| `overlay.bin`, `assets/extracted`, `build_manual` | Artefatos | Descartados |

## O que foi integrado

### Inteligência (`Brain` + `Wiki`)
- Reconhece:
  - `meu nome é ...`, `como eu me chamo?`
  - `eu gosto de ...`, `do que eu gosto?`
  - `anota ...`, `minhas anotações`, `apaga minhas anotações`
  - `me lembra de ... em 10 minutos`, `... às 15:30`, `... amanhã às 8h30`
  - `meus lembretes`, `apaga os lembretes`
  - `lembrete diário`, `lembrete diário às 8`, `desliga o lembrete diário`
  - contas (`2 + 3 * 4`, `15% de 200`, `2 elevado a 10`)
  - `que dia é hoje?`
  - `o que é ...`, `quem foi ...` (Wikipédia)
  - `pesquisa ...` / `procura ...` (navegador)
- O `Brain` só age quando o `Chat` não reconhece o pedido; comandos antigos continuam iguais.
- Contas usam um parser próprio, sem `eval`, com limite de tamanho e proteção contra divisão por zero.
- Wikipédia usa a API pública em português e limita a resposta a 600 caracteres.
- A busca abre o navegador interno do Bonzi.

### Memória e lembretes
- A memória atual foi **estendida**, não trocada:
  - listas `gosto:*` e `nota:*` em `facts`;
  - tabela `reminders` no mesmo `bonzi_memory.db`;
  - migração de banco 1 → 2 sem apagar fatos, mensagens ou preferências.
- `Memory.list`, `Memory.add`, `Memory.clear`, `Memory.remind`, `Memory.reminders`,
  `Memory.done` e `Memory.clearReminders`.
- O lembrete diário existente continua em Opções; agora aceita horário definido por chat.
- Lembretes avulsos usam `AlarmManager.setAndAllowWhileIdle`, com `PendingIntent` por id.
- `BootReceiver` reagenda tudo no boot e em `MY_PACKAGE_REPLACED`.
- `ReminderReceiver` mostra a notificação e remove o lembrete avulso concluído.

### Integrações do Android
- `MainActivity` é `singleTop` e trata `onNewIntent`.
- Filtros `ACTION_SEND` e `ACTION_PROCESS_TEXT` com o rótulo "Bonzi, leia isto" permitem mandar
  texto de outro app para o Bonzi ler em voz alta (limite de 3.000 caracteres).
- Atalhos no ícone: `Contar piada`, `Cantar`, `Curiosidade`, via `res/xml/shortcuts.xml`.
- `android.hardware.microphone` ficou `required=false`; o app instala em aparelhos sem microfone.

### Release
- `isMinifyEnabled = true`, `isShrinkResources = true` e `proguard-rules.pro`.
- Versão 1.7 / versionCode 8.
- Mantidos `allowBackup=false`, `targetSdk 35`, `minSdk 24` e a mesma chave de release.

## O que não foi integrado e por quê

### eSpeak NG e músicas nota por nota
Continuam bloqueados por licença: eSpeak NG é GPLv3 e o projeto é MIT. O TTS do Android segue no
lugar. As 19 músicas e o `musicas.txt` não foram adicionados.

### Banco de dados alternativo da 1.7
A `Memory` da pasta 1.7 usa outro esquema (`memoria.db`, tabelas `fact/line/reminder`). Trocá-la
apagaria a memória já gravada pelos usuários da 1.3/1.4. Por isso o esquema atual foi ampliado
com migração. O comportamento novo foi preservado, os dados antigos também.

### Classes alternativas
`MainActivity`, `Persona`, `BonziVoice`, `BonziBar`, `OptionsActivity` e `Chat` da pasta são mais
antigas e removeriam recursos da 1.4/1.6. Foram usados apenas os trechos novos.

## Verificação executada

- `./gradlew assembleDebug assembleRelease lintVitalRelease --no-daemon`: **BUILD SUCCESSFUL**.
- R8 aplicado no release (`minifyReleaseWithR8`, `shrinkReleaseRes`).
- `aapt dump badging`: `versionCode 8`, `versionName 1.7`, `minSdk 24`, `targetSdk 35`.
- `apksigner verify`: `CN=BonziBuddy`.
- 53 testes unitários: **OK (53 tests)**, incluindo `BrainTest` (memória, lembretes, contas,
  data, Wikipédia e comandos que não devem ser roubados do `Chat`).
- Manifesto do APK contém `ACTION_SEND`, `ACTION_PROCESS_TEXT`, `android.app.shortcuts`,
  `ReminderReceiver`, `MY_PACKAGE_REPLACED` e `launchMode=singleTop`.

## Limites

- Não executado em aparelho real. Microfone, áudio, notificações, alarmes, leitura por outros apps
  e atalhos continuam pendentes de teste manual.
- `AlarmManager` pode atrasar lembretes alguns minutos para poupar bateria; o app não promete
  precisão ao segundo.
- A Wikipédia depende de internet e da API pública; não há cache offline das respostas.
- R8 foi validado por build e inspeção do APK, não por execução em dispositivo.
- As 19 músicas originais continuam bloqueadas pela licença do eSpeak NG.
