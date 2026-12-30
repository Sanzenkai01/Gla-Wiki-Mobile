# Wiki GLA

Aplicativo Android para consultar a [Wiki GLA](https://wiki.gla.com.br/) em português e inglês, feito com Kotlin, Jetpack Compose e Material 3.

## Baixar o aplicativo

> **Status atual:** ainda não existe uma release publicada em `Sanzenkai01/Gla-Wiki-Mobile`. Portanto, o download direto ainda não está disponível.

Quando uma release estiver publicada, o link direto será:

[Baixar a última versão do APK](https://github.com/Sanzenkai01/Gla-Wiki-Mobile/releases/latest/download/app-release.apk)

O repositório está privado: a página e o download exigem autenticação no GitHub com acesso ao repositório. Para disponibilizar o APK a qualquer pessoa sem login, o repositório precisa ser tornado público e uma release precisa ser publicada.

O arquivo será publicado como `app-release.apk` nas releases do repositório. Confirme o SHA-256 disponível ao lado do APK antes de instalar.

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
