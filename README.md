# Wiki GLA

Aplicativo Android para consultar a [Wiki GLA](https://wiki.gla.com.br/) em português e inglês, feito com Kotlin, Jetpack Compose e Material 3.

## Baixar o aplicativo

[Baixar a última versão do APK](https://github.com/Sanzenkai01/Gla-Wiki-Mobile/releases/latest/download/app-release.apk)

O arquivo é publicado como `app-release.apk` nas releases do repositório. Para atualizar, baixe a nova versão e confirme o SHA-256 disponível ao lado do APK na release.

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
