# Fala Música

App Android que fala o nome da música e do artista quando uma faixa começa, para você não precisar olhar a tela.

> **Feito por IA:** pedi a uma inteligência artificial (Claude, da Anthropic) para criar este app. O código, o APK e este texto foram gerados por ela.

## O que faz

- Funciona com Spotify, YouTube Music, Amazon Music, Deezer e outros apps de música
- Abaixa o volume da música enquanto fala
- Opções: falar o artista primeiro, anunciar só com fone ou Bluetooth, incluir outros apps
- Não tem permissão de internet

## Como instalar

1. Baixe o `FalaMusica.apk` e instale no celular (Android 6 ou mais recente).
2. Abra o app e permita o **acesso às notificações**. É essa permissão que deixa o app ver qual música está tocando.
3. Toque em "Testar a voz" e coloque uma música.

Se o Android bloquear a instalação por o app não ser registrado, instale pelo computador com `adb install FalaMusica.apk`.

## Como compilar

No Linux (Ubuntu), instale um JDK e os pacotes `aapt dalvik-exchange zipalign apksigner android-sdk-platform-23`, depois rode:

```
./compilar.sh
```

O script cria uma chave de assinatura nova se não existir. Um APK assinado com outra chave não instala por cima deste: desinstale o anterior antes.

## Aviso

Projeto pessoal e experimental, oferecido sem garantias.
