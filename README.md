# Kepler App (Android)

Aplicativo Android para controle remoto e integração bidirecional com o [Kepler](https://github.com/MarleyS439/kepler) na rede local.

## Funcionalidades

- **Pareamento local:** conexão via WebSocket com leitura de QR Code (Play Services Code Scanner) ou código/PIN gerado pelo comando `/remote` no Kepler Desktop.
- **Chat em tempo real:** envio de mensagens de texto, visualização de respostas em streaming (com suporte a Markdown), etapas de ferramentas e cartões de aviso.
- **Ações no aparelho:** suporte a comandos enviados pelo Kepler Desktop (`open_url`, `clipboard` e `notify`).
- **Síntese de voz (TTS):** leitura de respostas diretamente no Android.

## Stack

- **Linguagem:** Kotlin (JVM 11)
- **UI:** Jetpack Compose + Material 3
- **Rede & Serialização:** OkHttp (WebSocket) + `kotlinx.serialization`
- **Persistência:** AndroidX DataStore Preferences
- **SDK:** `minSdk = 28`, `targetSdk = 36`, `compileSdk = 37`

## Como compilar

```bash
./gradlew assembleDebug
```

Para executar os testes unitários:

```bash
./gradlew testDebugUnitTest
```
