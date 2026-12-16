# Agenda Gamer — como gerar o APK

## Opção 1: GitHub (sem instalar nada)
1. Crie um repositório no GitHub e envie todo o conteúdo desta pasta (inclusive a pasta oculta .github).
2. Abra a aba **Actions**. O workflow "Gerar APK" roda sozinho (ou clique em "Run workflow").
3. Quando terminar (~3 min), abra a execução e baixe **AgendaGamer-apk** em "Artifacts".
4. Descompacte, passe o .apk para o celular e instale (permita "fontes desconhecidas").

## Opção 2: Android Studio
1. File > Open > selecione a pasta AgendaGamer.
2. Aguarde o Gradle sincronizar.
3. Build > Build Bundle(s) / APK(s) > Build APK(s).

## Editar o app
A interface inteira está em app/src/main/assets/index.html.
Você pode abrir esse arquivo no navegador do PC para testar antes de gerar o APK.

## Releases e atualização
Cada push na `main` publica uma Release (tag vVERSÃO, lida de `versionName`). Aumente `versionCode` e `versionName` em `app/build.gradle` a cada versão nova. O link fixo do APK está no README.

## Versão Windows
O mesmo workflow gera também o artifact **AgendaGamer-windows**, com:
- `Agenda Gamer Setup 1.1.0.exe` (instalador)
- `AgendaGamer-portatil.exe` (roda sem instalar)

## Sincronização
No app: ⚙️ > Sincronização na nuvem. Use a mesma chave (token do GitHub com permissão "gist") em todos os aparelhos.
