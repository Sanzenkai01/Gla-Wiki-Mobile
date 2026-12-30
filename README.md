# Wiki GLA

Aplicativo Android para consultar a [Wiki GLA](https://wiki.gla.com.br/) em português e inglês, feito com Kotlin, Jetpack Compose e Material 3.

## Baixar o aplicativo

> **Status atual:** ainda não existe uma release publicada em `Sanzenkai01/Gla-Wiki-Mobile`. Portanto, o APK ainda não está disponível para download.

[Abrir a página de releases](https://github.com/Sanzenkai01/Gla-Wiki-Mobile/releases)

Quando uma release estiver publicada, o APK será disponibilizado como `app-release.apk`. Confirme o SHA-256 disponível ao lado do APK antes de instalar.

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
