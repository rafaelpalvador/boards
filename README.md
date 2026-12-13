# Bordas

App leve de **gestos de borda para Android** (Jetpack Compose + Material 3). Coloca alças configuráveis nas bordas esquerda e/ou direita da tela e transforma deslizes curtos, longos, diagonais e verticais em ações do sistema, mídia, volume, lanterna, apps, telas internas e links.

## Instalação e atualizações pelo Obtainium

- **Repositório no Obtainium:** `https://github.com/rafaelpalvador/boards`
- **[Adicionar direto no Obtainium (1 toque)](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22app.bordas.gestos%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Frafaelpalvador%2Fboards%22%2C%22author%22%3A%22rafaelpalvador%22%2C%22name%22%3A%22Bordas%22%2C%22preferredApkIndex%22%3A0%2C%22additionalSettings%22%3A%22%7B%5C%22includePrereleases%5C%22%3Afalse%2C%5C%22fallbackToOlderReleases%5C%22%3Atrue%2C%5C%22filterReleaseTitlesByRegEx%5C%22%3A%5C%22%5EBordas%5C%22%2C%5C%22filterReleaseNotesByRegEx%5C%22%3A%5C%22%5C%22%2C%5C%22verifyLatestTag%5C%22%3Afalse%2C%5C%22dontSortReleasesList%5C%22%3Afalse%2C%5C%22useLatestAssetDateAsReleaseDate%5C%22%3Afalse%2C%5C%22trackOnly%5C%22%3Afalse%2C%5C%22versionExtractionRegEx%5C%22%3A%5C%22%5C%22%2C%5C%22matchGroupToUse%5C%22%3A%5C%22%5C%22%2C%5C%22versionDetection%5C%22%3Atrue%2C%5C%22releaseDateAsVersion%5C%22%3Afalse%2C%5C%22apkFilterRegEx%5C%22%3A%5C%22%5EBordas%5C%22%2C%5C%22invertAPKFilter%5C%22%3Afalse%2C%5C%22autoApkFilterByArch%5C%22%3Atrue%2C%5C%22appName%5C%22%3A%5C%22Bordas%5C%22%2C%5C%22exemptFromBackgroundUpdates%5C%22%3Afalse%2C%5C%22skipUpdateNotifications%5C%22%3Afalse%2C%5C%22about%5C%22%3A%5C%22%5C%22%7D%22%7D)**

## Recursos

- **8 gestos por borda**: Reto, Diagonal para cima, Diagonal para baixo (curto e longo), Para cima e Para baixo.
- **26 ações**: Voltar, Tela inicial, Recentes, Último app, Notificações, Configurações rápidas, Captura de tela, Bloquear tela, Menu de energia, Tela dividida, Lanterna, Mídia (tocar/pausar, próxima, anterior), Volume, Câmera, Leitor de QR, Assistente, **Ação / atalho de um app** (ex.: Pagar, Pix, fluxos do Automate, Contatos, Configurações), **Intent ou Broadcast personalizado** (Activity ou Broadcast com extras), Abrir app, Abrir tela (Activity) e Abrir link/atalho.
- **Alças totalmente personalizáveis**: Posição, altura, largura de toque, visibilidade (inclusive 0% invisível), distância mínima, vibração diferenciada e feedback visual com seta.
- **Privacidade**: O serviço de acessibilidade apenas captura toques na alça e detecta o teclado aberto — não lê conteúdo da tela nem acessa a internet.
- **Bloco nas Configurações Rápidas** para ligar/pausar rapidamente.
- **Modo de teste** e lista de apps onde os gestos pausam automaticamente.

## Compilação local

```bash
./gradlew testDebugUnitTest assembleRelease
```

Para assinar uma build de release com sua keystore, defina as variáveis de ambiente:
- `BORDAS_KEYSTORE_FILE`
- `BORDAS_KEYSTORE_PASSWORD`
- `BORDAS_KEY_ALIAS`
- `BORDAS_KEY_PASSWORD`
