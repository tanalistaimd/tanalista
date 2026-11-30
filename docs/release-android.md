# APK Android e assinatura

A issue #47 pede **APK debug anexado à release** e instalação por terceiro.
O CI já produz esse APK. Um APK release assinado é uma preparação adicional;
não substitui revisão do PR, integração nem teste cronometrado.

## Chave do aplicativo

A chave de assinatura Android não é o par RSA usado pelo backend para JWT.
A chave local fica fora do Git em `~/.config/tanalista/release.jks`,
alias `tanalista`, formato JKS. Não gerar outra chave para atualizar o mesmo app.
Guardar uma cópia criptografada e as senhas no gerenciador da equipe, com acesso
restrito e responsável definido. Nunca publicar o arquivo junto do APK.

Se ainda não existir chave, execute no terminal com o JDK disponível:

```powershell
New-Item -ItemType Directory -Force "$env:USERPROFILE\.config\tanalista"
if (Test-Path "$env:USERPROFILE\.config\tanalista\release.jks") {
    throw 'A chave ja existe; nao sobrescreva.'
}
keytool -genkeypair -v `
  -keystore "$env:USERPROFILE\.config\tanalista\release.jks" `
  -storetype JKS -alias tanalista -keyalg RSA -keysize 3072 -validity 10000
```

Digite as senhas nos prompts, nunca em argumentos ou no chat. Se o JDK não
estiver no PATH, use o caminho completo de `keytool.exe` do JDK.

## Compilar com assinatura no PowerShell

O build lê somente estas variáveis do processo:

- `TANALISTA_KEYSTORE_PATH`: caminho absoluto do JKS.
- `TANALISTA_KEYSTORE_PASSWORD`: senha do armazenamento.
- `TANALISTA_KEY_ALIAS`: alias, normalmente `tanalista`.
- `TANALISTA_KEY_PASSWORD`: senha da entrada privada.

Atalho recomendado no terminal interativo, a partir da raiz do projeto
(solicita as duas senhas sem exibi-las e limpa as variáveis ao terminar):

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\build-signed-release.ps1
```

O script usa o caminho e alias padrão acima. Se forem diferentes, use o
procedimento equivalente abaixo ajustando caminho e alias:

```powershell
$store = Read-Host 'Senha do keystore' -AsSecureString
$key = Read-Host 'Senha da chave (repita a do keystore se forem iguais)' -AsSecureString
try {
    $env:TANALISTA_KEYSTORE_PATH = "$env:USERPROFILE\.config\tanalista\release.jks"
    $env:TANALISTA_KEY_ALIAS = 'tanalista'
    $env:TANALISTA_KEYSTORE_PASSWORD = [System.Net.NetworkCredential]::new('', $store).Password
    $env:TANALISTA_KEY_PASSWORD = [System.Net.NetworkCredential]::new('', $key).Password
    .\gradlew.bat :composeApp:assembleSignedRelease --no-configuration-cache --no-daemon
    if ($LASTEXITCODE -ne 0) { throw 'Build assinado falhou.' }
} finally {
    Remove-Item Env:TANALISTA_KEYSTORE_PATH, Env:TANALISTA_KEYSTORE_PASSWORD,
        Env:TANALISTA_KEY_ALIAS, Env:TANALISTA_KEY_PASSWORD -ErrorAction SilentlyContinue
    $store = $null
    $key = $null
}
```

As senhas são necessárias em texto claro no ambiente do processo de build,
mas não são impressas ou passadas por argumentos. Não use `--debug`, despejo
do ambiente nem build scan. Desative o configuration cache e o daemon nesse
build para não persistir o modelo com credenciais ou manter o processo vivo.
Não configurar segredos de assinatura no CI de pull requests.

Sem credenciais, `assembleDebug` continua funcionando. `assembleRelease`
sem credenciais gera um APK **não assinado**, que não deve ser distribuído.
`assembleSignedRelease` falha sem a configuração completa.

## Verificar e instalar

APK assinado esperado:
`composeApp/build/outputs/apk/release/composeApp-release.apk`.
Use o `apksigner` da versão instalada de Android SDK Build Tools:

```powershell
& '<Android SDK>\build-tools\<versao>\apksigner.bat' verify --verbose --print-certs `
  'composeApp/build/outputs/apk/release/composeApp-release.apk'
Get-FileHash 'composeApp/build/outputs/apk/release/composeApp-release.apk' -Algorithm SHA256
```

Verificação deve sair com código 0; registre hash e certificado público, nunca
a chave privada. O APK release exige HTTPS; a exceção HTTP é somente de debug.

Debug e release usam o mesmo application ID, mas têm assinaturas diferentes.
Não é possível atualizar debug com release usando `adb install -r`.
**Não desinstale o debug sem autorização:** isso apaga o banco local.
Prefira um aparelho/perfil de teste separado para a primeira instalação.
Não alterar o application ID ou assinar release com a chave debug como atalho.

## Entrega por terceiro

Após revisão, integração e CI verde na branch de entrega:

1. Anexar à release o APK debug exigido em #47; opcionalmente anexar o release
   assinado, com nomes inequívocos. Não publicar versão não assinada.
2. Registrar commit, versão, tipo de APK e SHA-256; nunca anexar JKS ou senhas.
3. Pedir a outra pessoa para seguir o README desde o download, cronometrando
   até conseguir usar o MVP. Meta de #47: menos de 15 minutos.
4. Registrar aparelho/Android, passos, tempo e problemas. A reprodução do
   backend por terceiro em #49 tem recorte separado e meta de 10 minutos.

Preparar o APK não fecha essas issues. Sem teste por terceiro, assinatura
verificada e decisão da equipe, a publicação segue pendente.

## Evidência do primeiro APK assinado

O mantenedor executou o script interativamente e o build terminou com sucesso.
O assistente verificou o APK com Android SDK Build Tools 37.0.0:

- `apksigner verify --verbose --print-certs`: exit code 0, `Verifies`,
  um assinante, esquema v2, chave RSA de 3072 bits.
- Pacote `br.ufrn.tanalista`, `versionCode=1`, `versionName=1.0`,
  Android mínimo API 24 e alvo API 37.
- Manifesto empacotado sem `debuggable`, `testOnly` ou exceção
  `usesCleartextTraffic`; o release não herda o manifesto de debug.
- SHA-256 do certificado público:
  `6b94e8f4077ea5e5be0c96190f4adf89569c565445a01e6ff26b1b3ce8c5997a`.
- SHA-256 do APK:
  `d8ae5421cd48b933a52489b39c727d958c4457cc48f769152f899964efe494fd`.

Esses hashes identificam este artefato local; builds futuros podem gerar outro
hash de APK. Conferir novamente ao publicar. Não foi instalado por cima do debug,
não houve desinstalação nem publicação. Instalação e teste por terceiro ainda
estão pendentes; os testes Android anteriores usaram o APK debug.
