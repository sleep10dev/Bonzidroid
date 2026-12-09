# BonziBuddy para Android

Reconstrução nativa do clássico assistente de desktop **BonziBuddy** para Android,
feita a partir da análise estática do instalador original do Windows
(`BonziBuddy432.exe`). O objetivo é preservar a ideia do personagem — o gorila
roxo que conversa, conta piadas e interage com o usuário — em um aplicativo
moderno, leve e offline.

> **Importante:** este projeto **não** executa o binário original. O BonziBuddy
> original é um programa VB6 com Microsoft Agent (ActiveX/OCX) que depende do
> Windows e não roda no Android. Aqui o personagem e os comportamentos foram
> **recriados** de forma nativa.

---

## O que é o projeto

- **Origem:** o `.exe` analisado é, na verdade, um instalador
  *Smart Install Maker v5.03* (Delphi/KOL) que carrega o pacote BonziBuddy 4.
- **Análise:** feita com ferramentas de engenharia reversa (REA + Ghidra),
  identificando formato, imports, recursos, strings e o conteúdo do payload.
- **Resultado:** um app Android em Java que recria o conceito do assistente,
  sem código proprietário original e sem adware, spyware ou rastreamento.

## Funcionalidades já implementadas

- Personagem roxo animado com balão de fala.
- **Text-to-Speech** usando o motor nativo do Android (com preferência por
  português, fallback para inglês).
- Conteúdo interativo:
  - Piadas
  - Curiosidades
  - Músicas
  - Histórias
  - Fortunas
  - Dicas
- Interação por texto: o usuário digita e o Bonzi responde/fala.
- Comandos por palavra-chave (ex.: `piada`, `fato`, `cante`, `história`,
  `sorte`, `hora`, `compartilhar`, `oi`, `tchau`).
- Saudação automática conforme o horário do dia.
- Botão de compartilhamento do que o Bonzi "disse".
- Tela "Sobre" com contexto do port e limitações.
- Funciona **100% offline**.

## Estrutura do repositório

```
bonzi-android-port/
├─ android/BonziBuddy/         # Projeto Android nativo (Java + Gradle)
│  └─ app/src/main/            # Código, layout, recursos e manifest
├─ build/                      # APK compilado (BonziBuddy-debug.apk)
├─ analysis/                   # Relatório de engenharia reversa e artefatos
├─ assets/extracted/           # Mídia extraída do instalador original
├─ documentation/              # Documentação técnica do port
└─ STATUS.md                   # Estado atual do trabalho
```

Ficha técnica do app:

| Item        | Valor                         |
|-------------|-------------------------------|
| Pacote      | `com.bonzibuddy.app`          |
| Linguagem   | Java                          |
| minSdk      | 24 (Android 7.0)              |
| targetSdk   | 34 (Android 14)               |
| Permissão   | `INTERNET` (reservada; uso offline) |

## Como instalar

1. Copie `build/BonziBuddy-debug.apk` para o celular e instale
   (habilite "instalar de fonte desconhecida").
2. Ou via ADB:

   ```bash
   adb install -r build/BonziBuddy-debug.apk
   ```

## Como compilar

Há dois caminhos documentados:

- **Manual (sem Gradle):** usando `aapt2`, `javac`, `d8`, `zipalign` e
  `apksigner`. Passo a passo completo em
  [`documentation/README-port.md`](documentation/README-port.md).
- **Gradle:** o projeto em `android/BonziBuddy/` está configurado para build
  padrão (`./gradlew assembleDebug`), caso o Android Studio/Gradle esteja
  disponível no ambiente.

## O que ainda falta / limitações

- **Teste em dispositivo/emulador:** o APK foi gerado e validado
  estruturalmente, mas ainda não foi executado em um dispositivo real neste
  ambiente (sem ADB conectado).
- **Personagem original:** a arte é uma recriação vetorial, não o agente 3D/ACS
  original do Microsoft Agent.
- **Voz:** usa o TTS do Android, não o Microsoft Speech/Agent.
- **Conteúdo:** piadas, fatos, histórias e músicas são originais/recriados, não
  copiados dos arquivos `.nbd` proprietários.
- **Recursos do original não portados** (dependentes de Windows/ActiveX):
  - Jogos originais (checkers, solitaire, jigsaw)
  - Leitor de e-mail (POP3/SMTP)
  - Navegador embutido
  - Skins do ActiveSkin
  - Integração com registro do Windows
  - Utilitário "speedup" e atualizações online
- **Extração completa do payload:** o formato do instalador SIM é proprietário;
  a análise usou metadados, strings e recuperação de mídia, não uma extração
  completa dos executáveis internos.

Possíveis próximos passos: testar em aparelho real, ajustar layout para telas
pequenas, adicionar mais conteúdo, e avaliar a viabilidade de portar alguns dos
jogos para Android.

## Licença

O código deste projeto está sob a licença **MIT** — veja o arquivo
[`LICENSE`](LICENSE). Em resumo: você pode usar, copiar, modificar e
distribuir livremente, desde que mantenha o aviso de copyright.

> A licença cobre apenas o código deste repositório. Ela **não** concede
> direitos sobre a marca **BonziBuddy**, que pertence a seus respectivos
> titulares, nem sobre eventuais mídias de terceiros.

## Aviso legal

BonziBuddy é marca/produto histórico de terceiros. Este projeto é um exercício
técnico de reconstrução e compatibilidade baseado em análise estática. Não
inclui código proprietário original nem contorna DRM ou licenciamento.

---

Detalhes técnicos da análise: [`analysis/reverse-engineering-report.md`](analysis/reverse-engineering-report.md).
