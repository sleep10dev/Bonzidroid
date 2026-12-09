# BonziBuddy para Android 🦍

Uma recriação moderna do clássico **BonziBuddy**, o famoso gorila roxo que conversa, conta piadas e interage com o usuário. Desenvolvido nativamente para Android, funciona offline e dispensa os componentes indesejados do programa original.

> **Importante:** este projeto não executa o programa original do Windows. O personagem e suas funcionalidades foram recriados do zero para Android.

---

## 📌 Sobre o projeto

O BonziBuddy original foi feito para Windows, usando **VB6 + Microsoft Agent (ActiveX/OCX)** — tecnologias que não rodam no Android.

Este projeto nasceu da **análise estática do instalador original** (`BonziBuddy432.exe`) e tem como objetivo trazer o assistente de volta para os celulares, preservando sua proposta e personalidade: um companheiro roxo, simpático e um pouco bobo, sempre pronto para conversar.

O resultado é um app leve, sem anúncios, sem rastreamento e sem os serviços online já extintos do produto original.

---

## ✅ O que já tem

- 🦍 **Personagem animado** com balão de fala, piscar e boca falando.
- 🗣️ **Voz (TTS)** usando o motor de fala nativo do Android (preferência pt-BR quando disponível).
- 💬 **Conversa por texto** — digite e o Bonzi responde e fala.
- 🧠 **Memória local**: nome, preferências, anotações e histórico da conversa (SQLite, só no aparelho).
- 🎭 **Humor e personalidade** conforme horário, afeto e elogios/insultos.
- 😂 **Piadas**, **curiosidades**, **histórias**, **músicas**, **sorte** e **dicas** — 100+ conteúdos
  em pt-BR, sorteados sem repetição.
- 🕐 **Saudação automática** personalizada com o seu nome.
- 🔎 **Comandos de memória**: *meu nome é...*, *eu gosto de...*, *lembra que...*,
  *o que você sabe sobre mim?*, *como você está?*, *esqueça tudo*.
- 🎙️ **Entrada por voz** (pt-BR), usando reconhecimento on-device/offline quando o aparelho tem o pacote.
- 🔔 **Lembrete diário** opcional em Opções: uma piada ou curiosidade às 9h.
- 🫧 **Animação de presença**: respiração/balanço conforme o humor, piscar e boca falando.
- 🔉 **Sons sintetizados** (pop, boing, risada, brilho, ronco) e expressões de rir, acenar e dormir;
  podem ser desligados em Opções.
- 📤 **Compartilhamento** da fala atual com outros apps.
- 🎨 **Personagens, skins e fundos** (Bonzi e Peedy).
- 🌐 **Navegador do Bonzi** com abas, favoritos, histórico e privacidade.
- 🎮 **Jogos**: Damas na Praia, Paciência do Bonzi e Quebra-cabeça.
- 📴 **Funciona offline** (só o navegador precisa de internet).

### 🛠️ Informações técnicas

| Item | Informação |
|---|---|
| Pacote | `com.bonzibuddy.app` |
| Linguagem | Java |
| Android mínimo | 7.0 (API 24) |
| Android alvo | 15 (API 35) |
| Versão | 1.3 (versionCode 4) |
| Testes | 33 unitários passando |
| Funcionamento | Offline, exceto o navegador |
| APK debug | `build/BonziBuddy-debug.apk` |
| APK release | `build/BonziBuddy-1.3-release.apk` (assinado) |

### 📁 Estrutura do repositório

```
Bonzidroid/
├─ android/BonziBuddy/     # Projeto Android (Java + Gradle)
├─ build/                  # APK 1.3 compilado
├─ analysis/               # Relatório de engenharia reversa
├─ documentation/          # Documentação técnica
├─ CHANGELOG.md            # Histórico de versões
├─ ROADMAP.md              # Próximos blocos
└─ STATUS.md               # Estado atual do trabalho
```

---

## 🚧 O que falta

Alguns recursos do BonziBuddy original ainda **não** estão disponíveis nesta versão:

- 🧪 **Testes em aparelhos físicos** — testado só em emulador (Android 14).
- 🎭 **Personagem 3D original** — a arte atual é uma recriação vetorial, não o agente ACS original.
- 🔊 **Voz original** — usamos o TTS do Android em vez do Microsoft Speech/Agent.
- 📧 **Leitor de e-mail** (POP3/SMTP).
- 🎨 **Skins originais do ActiveSkin** — as atuais são redesenhos.
- 🚀 **Utilitário "speedup"** e sistema de atualizações online.
- 📦 **Extração completa do payload** do instalador — o formato é proprietário; a análise usou metadados, strings e recuperação de mídia.

Próximos passos: veja [ROADMAP.md](ROADMAP.md).

---

## 📲 Instalação

1. Acesse a pasta uild/ do projeto.
2. Localize o arquivo BonziBuddy-debug.apk.
3. Copie o arquivo para seu celular Android.
4. Abra o arquivo baixado.
5. Caso solicitado, permita a instalacao de aplicativos dessa origem.
6. Conclua a instalacao e abra o BonziBuddy.

**Pronto!** Agora voce pode usar o BonziBuddy no seu Android.

Também é possível instalar via ADB:

```bash
adb install -r build/BonziBuddy-debug.apk
```

## 🔨 Como compilar

- **Manual (sem Gradle):** usando `aapt2`, `javac`, `d8`, `zipalign` e `apksigner`. Passo a passo em [`documentation/README-port.md`](documentation/README-port.md).
- **Android Studio / Gradle:** abra `android/BonziBuddy/` no Android Studio, faca Gradle Sync e use Build > Build APK(s) (ou `./gradlew assembleDebug` se o wrapper estiver presente). Veja `COMO_GERAR_APK.md`.

---

## 📄 Licença

Este projeto utiliza a licença **MIT**. O código pode ser utilizado, modificado e distribuído respeitando os termos da licença.

Consulte o arquivo [LICENSE](LICENSE) para mais informações.

**Observação:** a licença não concede direitos sobre a marca BonziBuddy ou materiais de terceiros.

---

## 🙏 Créditos e análise

O projeto foi desenvolvido com base em estudos do instalador original do BonziBuddy 4, incluindo a identificação do formato, recursos, strings e conteúdo do payload.

Para mais detalhes técnicos, consulte o [relatório de engenharia reversa](analysis/reverse-engineering-report.md) e a [documentação do port](documentation/README-port.md).

---

**BonziBuddy para Android** — um clássico revisitado para uma nova plataforma. 🦍💜
