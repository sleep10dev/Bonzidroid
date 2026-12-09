# Após gerar o APK no Android Studio

1. No Android Studio: Build > Build Bundle(s) / APK(s) > Build APK(s)
2. Clique em 'locate' na notificação
3. Copie o arquivo app-debug.apk para:
   C:\Users\User\Documents\Projeto Padrão\Bonzidroid\build\BonziBuddy-debug.apk

No PowerShell (substitua <CAMINHO_DO_APP_DEBUG> pelo caminho real mostrado no locate):
Copy-Item "<CAMINHO_DO_APP_DEBUG>" "C:\Users\User\Documents\Projeto Padrão\Bonzidroid\build\BonziBuddy-debug.apk" -Force
