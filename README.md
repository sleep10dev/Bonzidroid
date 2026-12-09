# BonziDroid

Uma recriação moderna do clássico **BonziBuddy**, o famoso gorila roxo que conversa, conta piadas e interage com o usuário. Desenvolvido para Android, com funcionamento offline e sem os componentes indesejados do programa original.

> **Importante:** este projeto não executa nem utiliza o programa original do Windows. O personagem e suas funcionalidades foram recriados nativamente para Android.

## Sobre o projeto

O BonziBuddy original foi desenvolvido para Windows e depende de tecnologias que não são compatíveis com Android.

Este projeto surgiu da análise do instalador original e tem como objetivo trazer uma nova versão do assistente para dispositivos Android, preservando sua proposta e personalidade.

## Funcionalidades

- 🦍 Personagem roxo animado com balões de fala.
- 🗣️ Voz usando o sistema de fala do Android (TTS).
- 💬 Conversas por texto.
- 😂 Piadas e curiosidades.
- 📖 Histórias e músicas.
- 🔮 Previsões e dicas.
- ⏰ Saudações automáticas conforme o horário.
- 📤 Compartilhamento das respostas.
- 📱 Interface nativa para Android.
- 📴 Funcionamento 100% offline.

## Informações técnicas

| Item | Informação |
|---|---|
| Pacote | `com.bonzibuddy.app` |
| Linguagem | Java |
| Android mínimo | 7.0 (API 24) |
| Android alvo | 14 (API 34) |
| Funcionamento | Offline |

## Estrutura do projeto

```text
bonzi-android-port/
├── android/BonziBuddy/  # Aplicativo Android
├── build/               # APK compilado
├── analysis/            # Análise do programa original
├── assets/extracted/    # Recursos extraídos
├── documentation/       # Documentação
└── STATUS.md            # Estado do projeto
```

## Instalação

1. Acesse a pasta `build/`.
2. Transfira `BonziBuddy-debug.apk` para seu celular.
3. Instale o aplicativo.

Também é possível instalar pelo ADB:

```bash
adb install -r build/BonziBuddy-debug.apk
```

## Compilação

O projeto pode ser compilado pelo Gradle:

```bash
cd android/BonziBuddy
./gradlew assembleDebug
```

Instruções alternativas de compilação estão disponíveis em [README-port.md](documentation/README-port.md).

## Limitações atuais

Alguns recursos do BonziBuddy original não estão presentes nesta versão, principalmente aqueles que dependiam exclusivamente do Windows.

- Não utiliza o personagem 3D original.
- A voz é gerada pelo Android.
- Os jogos originais ainda não foram recriados.
- Não possui integração com e-mail ou navegador.
- Ainda precisa de testes em dispositivos reais.

## Licença

Este projeto utiliza a licença **MIT**. Você pode consultar, modificar e distribuir o código, respeitando os termos da licença.

Consulte o arquivo [LICENSE](LICENSE) para mais informações.

**Observação:** a licença não concede direitos sobre a marca BonziBuddy ou materiais de terceiros.

## Créditos e análise

O projeto foi desenvolvido com base em estudos do instalador original do BonziBuddy 4, utilizando ferramentas de análise de software.

Para mais detalhes técnicos, consulte o [relatório de engenharia reversa](analysis/reverse-engineering-report.md).

---

**BonziBuddy para Android** — um clássico revisitado para uma nova plataforma.
