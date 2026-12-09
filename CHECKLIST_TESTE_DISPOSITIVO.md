# Checklist rapido (quando tiver dispositivo/ADB) — sem Android Studio

1. Conectar celular com USB debugging ativo (ou emulador rodando).
2. Verificar:
   `powershell
   adb devices
   `
3. Instalar (substitui se ja existir):
   `powershell
   adb install -r "C:\Users\User\Documents\Projeto Padrão\Bonzidroid\build\BonziBuddy-debug.apk"
   `
4. Validar no app:
   - Abre sem crash.
   - Botoes: Piada, Curiosidade, Cantar, Historia, Sorte, Sobre.
   - Campo de texto: digite piada, hora, compartilhar, oi e Enter/Falar.
   - Toque no personagem (fala surpresa).
   - TTS: se nao falar em pt-BR, conferir idioma/voz no Android (app avisa na tela em alguns casos).
   - Rotacao da tela: layout continua legivel (ScrollView).
