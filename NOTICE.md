# Avisos de licença e terceiros

O código deste projeto é distribuído sob a licença MIT (veja `LICENSE`). A licença **não** cobre
marca, personagens ou mídia de terceiros.

## Personagens Microsoft Agent (.acs)

`android/BonziBuddy/app/src/main/assets/bonzi.acs`, `peedy.acs` e `merlin.acs` são personagens do
Microsoft Agent. Os direitos sobre BonziBuddy, Peedy e Merlin pertencem aos seus titulares.
Eles foram incluídos neste repositório a pedido do responsável pelo projeto, para uso pessoal/
experimental. Não são cobertos pela MIT e não devem ser redistribuídos comercialmente sem
autorização dos titulares. Se preferir não distribuí-los, remova os três arquivos: o app cai
automaticamente na arte vetorial própria (`res/drawable/*_character.xml`).

Os sons reproduzidos por `BonziSprite` vêm dos próprios arquivos `.acs` e seguem a mesma regra.

## Ícone e imagens dos jogos

`res/mipmap-*/ic_launcher*.png`, `res/mipmap-xxxhdpi/ic_launcher_bg.png`,
`res/mipmap-xxxhdpi/ic_launcher_fg.png` e `assets/jogos/*.jpg` foram recuperados do instalador
original do BonziBuddy. São mídia de terceiros, não cobertos pela MIT, e seguem a mesma regra dos
personagens: uso pessoal/experimental, sem redistribuição comercial sem autorização.

## eSpeak NG (não incluído)

A pasta de possíveis atualizações contém `libttsespeak.so` e `espeak.zip`, do eSpeak NG.
O eSpeak NG é distribuído sob **GPLv3**; incorporá-lo a este app MIT exigiria compatibilizar a
licença do conjunto. Por isso ele **não** foi integrado nesta versão. A voz usada é a do Android
(`TextToSpeech`), com a boca do personagem sincronizada por um ritmo aproximado.

## Correio do Bonzi

O cliente POP3/SMTP usa somente bibliotecas do Android e conexões TLS. A senha é cifrada com uma
chave do Android Keystore e não sai do aparelho. O usuário precisa informar servidor, porta e
credenciais; nada é enviado a servidores do projeto. Contas com verificação em duas etapas podem
exigir uma "senha de aplicativo" do provedor.

## Mídia de referência

`assets/extracted/` da pasta de propostas contém falsos positivos do carving (BMP/JPG/WAV
inválidos) e não é usado. O relatório de engenharia reversa é documentação, não código de terceiros.
