# Documentação do Port Android — BonziBuddy

## O que foi feito
- Análise estática do `BonziBuddy432.exe` com REA (Ghidra + inspectores PE): identificação de formato, imports, recursos, strings e overlay.
- Confirmação de que o .exe é um instalador **Smart Install Maker v5.03** (Delphi/KOL) contendo o pacote BonziBuddy432.
- Reconstrução de um app Android nativo (Java/Android SDK) que preserva o conceito do BonziBuddy:
  personagem roxo animado, fala por TTS, piadas, fatos, músicas, histórias, fortuna, memória local,
  humor, navegador com abas e três jogos offline.

## Projeto
- Fonte Android: `android/BonziBuddy/`
- APK debug: `build/BonziBuddy-debug.apk`
- Pacote: `com.bonzibuddy.app`
- minSdk 24 (Android 7.0) / targetSdk 35
- Versão 1.3 (versionCode 4)
- Permissão: `INTERNET` (reservada; o app funciona offline, exceto o navegador)

## Como compilar (manual, sem Gradle)
Pré-requisitos: JDK 17+ e Android SDK (build-tools 34.0.0, platform android-34).

1. Compilar recursos:
   - `aapt2 compile --dir app/src/main/res -o build_manual/compiled_res.zip`
   - `aapt2 link -I <android.jar> --manifest app/src/main/AndroidManifest.xml --java build_manual/gen -o build_manual/base.apk build_manual/compiled_res.zip`
2. Compilar Java:
   - `javac -source 8 -target 8 -classpath <android.jar> -d build_manual/obj app/src/main/java/com/bonzibuddy/app/MainActivity.java build_manual/gen/com/bonzibuddy/app/R.java`
3. Dex + empacotar:
   - `d8 --lib <android.jar> --output build_manual/apk build_manual/obj/**/*.class`
   - adicionar `classes.dex` ao `base.apk` (zip/jar), zipalign, apksigner.

(Os caminhos completos do ambiente usado estão no relatório de engenharia reversa.)

## Instalação
- Copiar `build/BonziBuddy-debug.apk` para o celular e instalar (permitir instalação de fonte confiável).
- Ou via ADB: `adb install -r build/BonziBuddy-debug.apk`

## Limitações / diferenças em relação ao original
- **Não é o binário original rodando**: o original é VB6 + Microsoft Agent (MSAgent/Bonzi.acs) + ActiveX/OCX Windows; isso não roda nativamente no Android.
- O personagem é uma recriação vetorial (não o agente 3D/ACS original).
- TTS usa o motor Android (`TextToSpeech`) em vez do Microsoft Speech/Agent.
- Conteúdo (piadas/fatos/histórias/músicas) é original/recriado, não copiado dos arquivos `.nbd` proprietários.
- Sem adware, sem spyware, sem coleta de dados, sem mudanças de homepage, sem servidores originais defuntos.
- Funcionalidades originais ainda não portadas (dependentes de Windows/ActiveX): leitor de e-mail
  POP3/SMTP, skins ActiveSkin originais, integração de registro Windows, "speedup", downloads/updates.
- Navegador, Damas, Paciência e Quebra-cabeça já estão implementados na versão 1.3.
- Memória/personalidade usam SQLite local e não enviam nada para a rede.
- O instalador SIM contém o payload; a extração completa do payload SIM não foi automatizada (formato proprietário). A análise usou metadados/strings/recursos e carving de mídia.

## Aviso legal
BonziBuddy é uma marca/produto histórico de terceiros. Este port é um exercício técnico de reconstrução/compatibilidade baseado em análise estática; não inclui código proprietário original nem contorna DRM/licenciamento.
