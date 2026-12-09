# BUILD_REPORT — Bonzidroid 1.3

Data: 2026-12-09 16:11 (America/Sao_Paulo)

## Ambiente
- JDK 21.0.13.1 (Microsoft OpenJDK; definido em `org.gradle.java.home`)
- Gradle wrapper 8.4 · AGP 8.2.2
- Android SDK 35 em `C:/Users/User/AppData/Local/Android/Sdk`
- Caminho do projeto com acento/espaço: `android.overridePathCheck=true`

## Comandos
```
cd android/BonziBuddy
./gradlew assembleDebug assembleRelease --no-daemon
```

## Resultado
- `BUILD SUCCESSFUL` — APK em `app/build/outputs/apk/debug/app-debug.apk`.
- Publicado em `build/BonziBuddy-debug.apk` e `build/BonziBuddy-1.3-debug.apk`.
- Release: 142.431 bytes → `build/BonziBuddy-1.3-release.apk`,
  assinado com `CN=BonziBuddy` (chave `bonzi-release.jks`).
- `aapt dump badging`: `com.bonzibuddy.app`, versionCode 4, versionName 1.3, minSdk 24,
  targetSdk 35, permissões `INTERNET`, `POST_NOTIFICATIONS`, `RECORD_AUDIO`,
  `RECEIVE_BOOT_COMPLETED`, `allowBackup=false`.
- `apksigner verify`: debug com `CN=BonziBuddy Debug` (mesma chave da 1.1/1.2); release com `CN=BonziBuddy`.

## Testes
- 33 testes unitários executados diretamente com JUnit: **OK (33 tests)**.
- `./gradlew testDebugUnitTest` falha no runner do Gradle com `ClassNotFoundException` para as
  próprias classes de teste; é limitação do caminho não-ASCII (`Projeto Padrão`),
  não das regras. O build do APK não é afetado.

## Não executado
- Instalação em aparelho físico/emulador (sem dispositivo ADB; AVD sem driver de hipervisor).
- Lint e testes instrumentados.
