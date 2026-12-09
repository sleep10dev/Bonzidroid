# BonziBuddy para Android

Uma recriacao moderna do classico **BonziBuddy** para Android. O personagem e as funcionalidades foram recriados do zero (app nativo em Java), sem executar o instalador/binario original do Windows.

> Importante: este projeto nao roda o BonziBuddy original de Windows (VB6 + Microsoft Agent/ActiveX). Esta e uma port/reconstrucao para Android, offline e sem adware/spyware.

---

## Sobre o projeto

O BonziBuddy original foi feito para Windows usando tecnologias antigas (VB6 + Microsoft Agent). Este repositorio traz uma experiencia inspirada no conceito: um assistente roxo animado que fala, conta piadas, curiosidades, historias e interage por texto, funcionando 100% offline.

---

## O que ja tem

- Personagem animado com balao de fala e animacoes simples.
- Voz (TTS) usando o motor nativo do Android (preferencia pt-BR quando disponivel).
- Conversa por texto: digite e o Bonzi responde e fala.
- Piadas, curiosidades, historias, musicas, sorte e dicas (conteudo em pt-BR no codigo atual).
- Saudacao automatica conforme o horario do dia.
- Comandos por palavra-chave (ex.: piada, curiosidade/ato, cantar/musica, historia, sorte, hora, compartilhar, oi/ola, sobre, juda).
- Compartilhamento de texto com outros apps.
- Funcionamento 100% offline (sem servidores online).

### Informacoes tecnicas

| Item | Informacao |
|---|---|
| Pacote | com.bonzibuddy.app |
| Linguagem | Java (Android) |
| minSdk | 24 (Android 7.0) |
| targetSdk / compileSdk | 34 (Android 14) |
| versionCode / versionName | 2 / 1.1 |
| Permissao | INTERNET (declarada; app funciona offline) |
| APK (build) | uild/BonziBuddy-debug.apk (09/12/2026, ~34 KB) |

### Estrutura do repositorio

`
Bonzidroid/
├─ android/BonziBuddy/     # Projeto Android (Gradle, Java)
├─ build/                  # APK final (BonziBuddy-debug.apk)
├─ analysis/               # Analise REA do instalador original
├─ assets/extracted/       # Midia extraida do instalador original (referencia)
├─ documentation/          # Documentacao adicional
├─ BUILD_REPORT.md         # Relatorio de build (terminal)
├─ COMO_GERAR_APK.md       # Como gerar/copiar APK
└─ STATUS.md               # Estado atual
`

---

## O que falta / limitacoes

- Testes em dispositivos reais/emulador (nao executados neste ambiente).
- Personagem 3D/ACS original do Windows nao portado (recriacao vetorial simples).
- Voz original do Microsoft Agent nao utilizada (usa TTS do Android).
- Jogos originais e recursos dependentes de Windows/ActiveX nao portados.
- Algumas pastas uild_manual* sao artefatos historicos de tentativas manuais.

---

## Instalacao

1. Acesse a pasta uild/.
2. Copie BonziBuddy-debug.apk para o celular Android.
3. Abra o arquivo no aparelho.
4. Se solicitado, permita instalacao de fontes desconhecidas/origem.
5. Instale e abra o app.

Instalacao via ADB (opcional):

`ash
adb install -r build/BonziBuddy-debug.apk
`

---

## Como compilar (sem Android Studio)

No diretorio ndroid/BonziBuddy/ (Windows PowerShell), com JDK 21 e Android SDK 34 configurados:

`powershell
cd "C:\Users\User\Documents\Projeto Padrão\Bonzidroid\android\BonziBuddy"
C:\Program Files\Microsoft\jdk-25.0.5.103-hotspot="C:\Program Files\Microsoft\jdk-21.0.13.103-hotspot"
="C:\Users\User\AppData\Local\Android\Sdk"
="C:\Users\User\AppData\Local\Android\Sdk"
C:\Users\User\AppData\Local\Microsoft\WindowsApps\Microsoft.PowerShell_8wekyb3d8bbwe;C:\Program Files\Microsoft\jdk-25.0.5.103-hotspot\bin;C:\Program Files\Microsoft\jdk-21.0.13.103-hotspot\bin;C:\WINDOWS\system32;C:\WINDOWS;C:\WINDOWS\System32\Wbem;C:\WINDOWS\System32\WindowsPowerShell\v1.0\;C:\WINDOWS\System32\OpenSSH\;C:\Program Files\nodejs\;C:\Program Files\Git\cmd;C:\Program Files\Cloudflare\Cloudflare WARP\;C:\Users\User\AppData\Local\Programs\Python\Python313\Scripts\;C:\Users\User\AppData\Local\Programs\Python\Python313\;C:\Users\User\AppData\Local\Programs\Python\Launcher\;C:\Users\User\AppData\Local\Microsoft\WindowsApps;C:\Users\User\AppData\Local\Programs\Antigravity IDE\bin;C:\Users\User\AppData\Roaming\npm;C:\Users\User\AppData\Local\Microsoft\WinGet\Packages\jqlang.jq_Microsoft.Winget.Source_8wekyb3d8bbwe;C:\Program Files\Git\bin;C:\Users\User\.local\bin;C:\Users\User\AppData\Local\spicetify;C:\Users\User\AppData\Local\Programs\Ollama;C:\Users\User\AppData\Local\Programs\GambiarraInfinite;C:\Users\User\.cache\opencode\bin\ripgrep\16.0.0-a140ac0ec5346e6a="C:\Program Files\Microsoft\jdk-25.0.5.103-hotspot\bin;" + C:\Users\User\AppData\Local\Microsoft\WindowsApps\Microsoft.PowerShell_8wekyb3d8bbwe;C:\Program Files\Microsoft\jdk-25.0.5.103-hotspot\bin;C:\Program Files\Microsoft\jdk-21.0.13.103-hotspot\bin;C:\WINDOWS\system32;C:\WINDOWS;C:\WINDOWS\System32\Wbem;C:\WINDOWS\System32\WindowsPowerShell\v1.0\;C:\WINDOWS\System32\OpenSSH\;C:\Program Files\nodejs\;C:\Program Files\Git\cmd;C:\Program Files\Cloudflare\Cloudflare WARP\;C:\Users\User\AppData\Local\Programs\Python\Python313\Scripts\;C:\Users\User\AppData\Local\Programs\Python\Python313\;C:\Users\User\AppData\Local\Programs\Python\Launcher\;C:\Users\User\AppData\Local\Microsoft\WindowsApps;C:\Users\User\AppData\Local\Programs\Antigravity IDE\bin;C:\Users\User\AppData\Roaming\npm;C:\Users\User\AppData\Local\Microsoft\WinGet\Packages\jqlang.jq_Microsoft.Winget.Source_8wekyb3d8bbwe;C:\Program Files\Git\bin;C:\Users\User\.local\bin;C:\Users\User\AppData\Local\spicetify;C:\Users\User\AppData\Local\Programs\Ollama;C:\Users\User\AppData\Local\Programs\GambiarraInfinite;C:\Users\User\.cache\opencode\bin\ripgrep\16.0.0-a140ac0ec5346e6a
.\gradlew clean assembleDebug --no-daemon
`

Copie o APK gerado:

`powershell
Copy-Item "android\BonziBuddy\app\build\outputs\apk\debug\app-debug.apk" "build\BonziBuddy-debug.apk" -Force
`

Detalhes: BUILD_REPORT.md e COMO_GERAR_APK.md.

---

## Licenca

MIT. Veja LICENSE. A licenca nao concede direitos sobre marca BonziBuddy ou materiais de terceiros.

---

## Creditos

Projeto baseado em analise estatica do instalador original (BonziBuddy432.exe) via REA. Veja nalysis/reverse-engineering-report.md e documentation/README-port.md.
