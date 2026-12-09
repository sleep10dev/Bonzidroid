# Como gerar o APK

Requer JDK 21 e Android SDK 34. Em `android/BonziBuddy`, crie `local.properties` com
`sdk.dir=C:/Users/<voce>/AppData/Local/Android/Sdk` (barras normais funcionam no Windows).
O projeto já traz `android.overridePathCheck=true` para o caminho com acento.

```
gradlew assembleDebug
```

Saída: `app/build/outputs/apk/debug/app-debug.apk`. Copie para `build/BonziBuddy-debug.apk`.

Testes: `gradlew testDebugUnitTest` (ou rode as classes de `app/src/test` direto com JUnit caso
o caminho do projeto tenha acento/espaço; o runner do Gradle pode não carregar as classes).

## Release

A chave de release já foi criada em `android/BonziBuddy/bonzi-release.jks`, com as senhas em
`android/BonziBuddy/keystore.properties`. Os dois estão no `.gitignore` e **não devem ser publicados**.
Faça backup dos dois: sem eles não é possível atualizar o app publicado.

Para gerar:

```
gradlew assembleRelease
```

Saída: `app/build/outputs/apk/release/app-release.apk` (assinado).

```
storeFile=...
storePassword=...
keyAlias=...
keyPassword=...
```

Depois: `gradlew assembleRelease`. Um APK com outra chave não instala por cima da versão de debug.
