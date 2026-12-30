# Wiki GLA

Aplicativo Android para consultar a [Wiki GLA](https://wiki.gla.com.br/) em português e inglês, feito com Kotlin, Jetpack Compose e Material 3.

## Baixar o aplicativo

[Baixar o APK de teste](https://github.com/Sanzenkai01/Gla-Wiki-Mobile/releases/download/teste-debug/wiki-gla-debug.apk)

Este APK é uma pré-release de teste, não assinada para distribuição oficial. Use-o apenas para validar o aplicativo.

Quando a release oficial assinada estiver publicada, o APK será disponibilizado como `app-release.apk`. Confirme o SHA-256 disponível ao lado do APK antes de instalar.

## Recursos

- Página inicial, categorias, artigos, busca e navegação entre links internos.
- Renderização móvel de tabelas e imagens por WebView restrito.
- Português e inglês.
- Favoritos, histórico e leitura offline.
- Sincronização segura de conteúdo público pela API da Wiki.
- Atualização do aplicativo com verificação de SHA-256.

## Desenvolvimento

```powershell
.\gradlew.bat test lintDebug assembleDebug
```

Consulte [documentação da assinatura](docs/android-signing.md) para configurar uma release assinada.

## Conteúdo e autorização

O projeto foi autorizado pelo diretor da Wiki e pelo CM do GLA. Somente conteúdo público é usado. O aplicativo não edita a Wiki, não faz login e não contorna bloqueios.
