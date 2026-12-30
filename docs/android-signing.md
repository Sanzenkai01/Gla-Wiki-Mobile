# Assinatura do APK

A release assina o APK somente em tags no formato `vX.Y.Z`.

## Criar uma chave nova

No computador com Java instalado:

```powershell
keytool -genkeypair -v -keystore wiki-gla-release.jks -alias wiki_gla -keyalg RSA -keysize 2048 -validity 10000
```

Guarde o keystore e as três senhas em local seguro. Não envie o arquivo ou as senhas ao repositório.

Para gerar o Secret `ANDROID_KEYSTORE_BASE64`:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("wiki-gla-release.jks"))
```

Cadastre no GitHub em **Settings > Secrets and variables > Actions > New repository secret**:

- `ANDROID_KEYSTORE_BASE64`: conteúdo Base64 do `.jks`.
- `ANDROID_KEYSTORE_PASSWORD`: senha do keystore.
- `ANDROID_KEY_ALIAS`: alias usado no `keytool` (ex.: `wiki_gla`).
- `ANDROID_KEY_PASSWORD`: senha da chave.

Nunca registre o `.jks`, o Base64 ou as senhas no repositório.
