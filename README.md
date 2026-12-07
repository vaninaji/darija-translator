# Darija Translator

![Java](https://img.shields.io/badge/Java-17-orange)
![Jakarta REST](https://img.shields.io/badge/Jakarta_REST-Jersey_3-blue)
![Chrome](https://img.shields.io/badge/Chrome_extension-Manifest_V3-green)
![React Native](https://img.shields.io/badge/React_Native-Expo-informational)

A REST service that translates English text into Moroccan Arabic (Darija) using a large language model, together with four clients: a Chrome extension, a Python command-line tool, a PHP web page and a React Native mobile app.

The backend is written in Java with Jakarta RESTful Web Services (Jersey) on an embedded Grizzly server. It supports Google Gemini and a local Ollama model, protects the endpoint with HTTP Basic authentication, and caches repeated translations in memory.
## Demo video

 [Watch the demo](https://drive.google.com/file/d/1dwPolpy07s578EmbrQbdSuHXyXNfwmUO/view?usp=sharing) 

## Table of contents

1. [Features](#features)
2. [Architecture](#architecture)
3. [Diagrams](#diagrams)
4. [Getting started](#getting-started)
5. [Configuration](#configuration)
6. [API reference](#api-reference)
7. [Clients](#clients)
8. [Testing](#testing)
9. [Project structure](#project-structure)
10. [Security considerations](#security-considerations)
11. [Known limitations](#known-limitations)
12. [Troubleshooting](#troubleshooting)
13. [Demo video](#demo-video)
14. [Author](#author)

## Features

- Single endpoint, `POST /api/translate`, returning Darija in Arabic script.
- Interchangeable LLM providers, selected with an environment variable: Google Gemini (default) or a local Ollama model.
- HTTP Basic authentication implemented as a JAX-RS `ContainerRequestFilter` (`AuthFilter`), with constant-time credential comparison.
- CORS support, including preflight requests, so the browser extension can call the server (`CorsFilter`).
- Thread-safe in-memory cache: repeated texts are answered without calling the LLM.
- Automatic retry when the LLM is overloaded (HTTP 503 and 429), and a clear 502 error when it cannot answer.
- Four clients sharing the same API: Chrome extension (side panel), Python, PHP and React Native.
- Extension extras: text-to-speech of the translation and voice input.

## Architecture

```mermaid
flowchart LR
    subgraph Clients
        EXT[Chrome extension]
        PY[Python client]
        PHP[PHP web client]
        RN[React Native app]
    end
    subgraph Server["Java REST server (Jersey + Grizzly)"]
        AUTH[AuthFilter] --> RES[TranslatorResource]
        RES --> CACHE[(In-memory cache)]
        RES --> LLM[LlmService]
        RES -.-> CORS[CorsFilter]
    end
    EXT & PY & PHP & RN -->|"POST /api/translate<br/>Basic Auth, JSON"| AUTH
    LLM -->|LLM_PROVIDER=gemini| GEM[Google Gemini API]
    LLM -->|LLM_PROVIDER=ollama| OLL[Ollama local model]
```

Request flow:

1. A client sends `POST /api/translate` with a JSON body and a Basic authentication header.
2. `AuthFilter` rejects missing or wrong credentials with 401.
3. `TranslatorResource` validates the text, then returns the cached translation if one exists.
4. Otherwise `LlmService` (Gemini or Ollama) produces the translation, which is cached and returned.
5. `CorsFilter` adds the `Access-Control-*` headers to every response, including errors.

## Diagrams

All diagrams are in [`docs/`](docs), as PlantUML sources (`.puml`) and rendered images (`.png`).

### Server class diagram

![Server class diagram](docs/class_diagramm.png)

### Client structure

![Client structure](docs/client_diagram.png)

### Deployment

![Deployment diagram](docs/deployment_diagramm.png)

### Sequence: translation request

![Translation request sequence](docs/sequence_diagram.png)

### Sequence: Chrome extension

![Extension sequence](docs/sequence_extension.png)

### Use cases

![Use case diagram](docs/use_case_diagram.png)

## Getting started

### Prerequisites

| Tool | Version | Used for |
|---|---|---|
| JDK | 17 or newer | Server |
| Maven | 3.9 or newer | Building the server |
| Python | 3.9 or newer | Python client (`pip install requests`) |
| PHP | 8 or newer, with the `curl` extension | PHP client |
| Node.js | Current LTS | Mobile app (Expo) |
| Google Chrome | 114 or newer | Extension (side panel API) |
| Gemini API key | Free key from [Google AI Studio](https://aistudio.google.com) | Gemini provider |
| Ollama | Optional | Local provider |

### 1. Clone the repository

```bash
git clone https://github.com/<your-user>/darija-translator.git
cd darija-translator
```

### 2. Build the server

```bash
cd server
mvn clean package
```

The build produces a single runnable jar at `server/target/translator.jar`.

### 3. Run the server with Gemini

PowerShell:

```powershell
$env:GEMINI_API_KEY = "your-key"
$env:GEMINI_MODEL   = "gemini-4-hydrogen"
$env:API_USER       = "admin"
$env:API_PASS       = "choose-a-password"
java -Dfile.encoding=UTF-8 -jar target/translator.jar
```

Linux and macOS:

```bash
export GEMINI_API_KEY="your-key" GEMINI_MODEL="gemini-4-hydrogen"
export API_USER=admin API_PASS="choose-a-password"
java -Dfile.encoding=UTF-8 -jar target/translator.jar
```

The console prints `Translator API on http://localhost:8080/api/translate`.

### 4. Run the server with a local Ollama model

```powershell
ollama pull qwen2.5:3b
$env:LLM_PROVIDER = "ollama"
$env:API_USER     = "admin"
$env:API_PASS     = "choose-a-password"
java -Dfile.encoding=UTF-8 -jar target/translator.jar
```

Stop the server before rebuilding: Windows locks the jar while it is running.

## Configuration

The server is configured only through environment variables. No secret is stored in the repository.

| Variable | Default | Description |
|---|---|---|
| `LLM_PROVIDER` | `gemini` | Translation backend: `gemini` or `ollama`. |
| `GEMINI_API_KEY` | none | API key, required when the provider is `gemini`. |
| `GEMINI_MODEL` | `gemini-4-hydrogen` | Gemini model name. Model names are retired regularly, so check the list available to your key in AI Studio. |
| `GEMINI_MODELS` | none | Optional comma-separated list of models, fastest first. The server falls back to the next one on 503, 429, 404 or timeout. |
| `GEMINI_THINKING_LEVEL` | none | Optional (`low`, `medium`, `high`). `low` shortens the answer time of thinking models. |
| `OLLAMA_MODEL` | `qwen2.5:3b` | Model used when the provider is `ollama`. |
| `API_USER` | `admin` | Basic authentication user name. |
| `API_PASS` | `change-me` | Basic authentication password. Always set your own value. |
| `PORT` | `8080` | HTTP port. |

## API reference

### `POST /api/translate`

| | |
|---|---|
| Authentication | HTTP Basic: `Authorization: Basic base64(user:password)` |
| Content type | `application/json` |
| Body | `{"text": "..."}`, up to 5000 characters |

Request:

```json
{
  "text": "Where is the train station?"
}
```

Response `200 OK`, first call:

```json
{
  "translation": "فين كاينة محطة التران؟",
  "cached": false
}
```

Response `200 OK`, same text again:

```json
{
  "translation": "فين كاينة محطة التران؟",
  "cached": true
}
```

### Error responses

All errors have the form `{"error": "message"}`.

| Code | Meaning |
|---|---|
| 400 | `text` is missing, empty or longer than 5000 characters, or the body is not valid JSON. |
| 401 | Credentials are missing or wrong. The response carries `WWW-Authenticate: Basic realm=translator`. |
| 502 | The LLM call failed: rate limit, overload, wrong key or wrong model name. |

### Examples

PowerShell needs `curl.exe` (plain `curl` is an alias of another command) and the JSON in a file:

```powershell
[IO.File]::WriteAllText("$PWD\body.json", '{"text":"Where is the train station?"}')
curl.exe -i -u admin:your-password -X POST http://localhost:8080/api/translate -H "Content-Type: application/json" --data-binary "@body.json"
```

Linux and macOS:

```bash
curl -i -u admin:your-password -X POST http://localhost:8080/api/translate \
  -H "Content-Type: application/json" \
  -d '{"text":"Where is the train station?"}'
```

## Clients

All clients call the same endpoint. Their built-in credentials are `admin` / `change-me`: change them to match the `API_PASS` the server was started with.

### Python command-line client

```bash
pip install requests
python client-python/translate_client.py "Where is the train station?"
python client-python/translate_client.py -p your-password "How much does this cost?"
python client-python/translate_client.py            # interactive mode
```

![Python client](docs/Screenshots/10-python-client.png)

### PHP web client

Set `$pass` at the top of `client-php/index.php`, then:

```bash
php -S localhost:8000 -t client-php
```

Open <http://localhost:8000>.

![PHP client](docs/Screenshots/11-php-client.png)

### Chrome extension

1. Start the server.
2. Open `chrome://extensions` and enable **Developer mode**.
3. Choose **Load unpacked** and select the `chrome-extension/` folder.
4. Open the side panel from the toolbar icon, expand **Settings**, enter the server password and choose **Save**.
5. Select text on any web page: it is copied into the panel automatically. Choose **Translate**, or right-click the selection and choose **Translate to Darija** to translate immediately.
6. **Read Aloud** speaks the result with an installed Arabic voice. **Speak (EN)** records an English sentence, translates it and reads the translation aloud. Chrome may open a separate tab once to request microphone access.

After editing extension files, reload the extension on `chrome://extensions` and refresh the open web pages, because content scripts only update when a page reloads.

![Extension side panel](docs/Screenshots/12-extension-menu.png)

### React Native app (Expo)

```bash
cd mobile-react-native
npm install
copy config.example.js config.js        # on Linux and macOS: cp config.example.js config.js
```

Edit `config.js`:

```js
export const API  = "http://192.168.1.20:8080/api/translate";   // LAN IP of the server, or a tunnel URL
export const USER = "admin";
export const PASS = "your-password";
```

Start the app with `npx expo start` and open it in Expo Go. The phone must be on the same Wi-Fi network as the server, and the firewall must allow TCP port 8080. When that is not possible, expose the server through a tunnel such as ngrok and use its HTTPS address as `API`. `config.js` is excluded from Git.

![Mobile app](docs/Screenshots/13-mobile-app.png)

## Testing

The endpoint was tested manually with cURL and Postman. The Postman collection can be exported to `docs/postman_collection.json`.

| Test | Expected result |
|---|---|
| Valid text with correct credentials | 200 and a translation |
| Same text a second time | 200 with `"cached": true` |
| Empty `text` | 400 |
| Malformed JSON | 400 |
| No credentials | 401 |
| Wrong password | 401 |
| `OPTIONS` preflight | 200 with `Access-Control-Allow-*` headers |
| Wrong Gemini key or model | 502 |

### Valid requests

![Valid request with cURL](docs/Screenshots/02-curl-valid-200.png)
![Valid request with Postman](docs/Screenshots/04-postman-valid-200.png)

### Input validation

![Empty text, cURL](docs/Screenshots/03-curl-empty-400.png)
![Empty text, Postman](docs/Screenshots/05-postman-empty-400.png)
![Invalid JSON, Postman](docs/Screenshots/06-postman-invalid-json-400.png)

### Authentication

No credentials returns 401, a wrong password returns 401, and correct credentials return 200.

![Authentication results](docs/Screenshots/07-auth-401-401-200.png)

### CORS preflight

![CORS preflight](docs/Screenshots/08-cors-preflight.png)

### Local model

A small local model follows the instruction to answer in Darija much less reliably than Gemini. Compare both providers on the same sentences before choosing one.

![Ollama result](docs/Screenshots/09-ollama-result.png)

## Project structure

```text
darija-translator/
├── chrome-extension/              Chrome extension (Manifest V3, side panel)
│   ├── manifest.json
│   ├── background.js              context menu, opens the panel, stores the selection
│   ├── content.js                 sends the selected text to the background script
│   ├── sidepanel.html
│   ├── sidepanel.js               panel logic, REST calls, speech
│   ├── mic.html
│   └── mic.js                     one-time microphone permission page
├── client-php/
│   └── index.php                  PHP web client
├── client-python/
│   └── translate_client.py        Python command-line client
├── mobile-react-native/           React Native (Expo) app
│   ├── App.js
│   ├── config.example.js          template for the ignored config.js
│   ├── app.json
│   └── package.json
├── server/                        Java REST service
│   ├── pom.xml
│   └── src/main/java/com/example/translator/
│       ├── Main.java              starts Grizzly, registers resource and filters
│       ├── TranslatorResource.java
│       ├── LlmService.java        provider interface and translation prompt
│       ├── GeminiService.java
│       ├── OllamaService.java
│       ├── AuthFilter.java
│       ├── CorsFilter.java
│       └── dto/
│           ├── TranslateRequest.java
│           └── TranslateResponse.java
├── docs/
│   ├── class_diagram.puml / .png
│   ├── client_diagram.puml / .png
│   ├── deployment_diagram.puml / .png
│   ├── sequence_diagram.puml / .png
│   ├── sequence_extension.puml / .png
│   ├── use_case_diagram.puml / .png
│   └── Screenshots/
└── README.md
```

## Security considerations

- HTTP Basic authentication only base64-encodes the password. Over plain HTTP, anyone on the network can read it. This is acceptable for local development; a production deployment must use HTTPS (TLS).
- The assignment refers to Jakarta Authentication. In an embedded Jersey and Grizzly application the standard approach is a JAX-RS `ContainerRequestFilter`, which is what `AuthFilter` is. On a full Jakarta EE server (Tomcat, Payara, WildFly) the same protection is configured by the container, with `<login-config>` and `<security-constraint>` in `web.xml` or a Jakarta Authentication module.
- Credentials are compared in constant time (`MessageDigest.isEqual`).
- The Gemini key is read from an environment variable and is never committed. `.gitignore` excludes `config.js`, `.env`, `*.key`, `run.local.*` and local test files.
- The extension stores the server password in the browser's extension storage, unencrypted. Its content script copies any text selected on a page into the side panel, so avoid selecting private text while the extension is loaded.
- Requests to the free tier of the Gemini API may be used by Google to improve its products. Do not send confidential text.

## Known limitations

- Free-tier models are rate limited and sometimes overloaded. The server retries, then returns 502.
- Gemini model names are retired regularly. A 404 from Gemini usually means the configured model is no longer available to your key.
- Output can drift toward Modern Standard Arabic. The prompt requests Darija and includes examples, but quality depends on the model.
- Text-to-speech uses the Arabic voices installed on the device, which are not Moroccan, so pronunciation is approximate.
- The cache lives in memory: it is lost on restart and is cleared when it grows beyond 500 entries.

## Troubleshooting

| Symptom | Likely cause and fix |
|---|---|
| `mvn` is not recognized | Maven is not installed or not on `PATH`. Run `mvn -v`, or use the Maven tool window in IntelliJ. |
| Build fails to delete `translator.jar` | The server is still running. Stop it, then rebuild. |
| `Address already in use` | Another process uses port 8080. Stop it or set `PORT`. |
| 502 with `GEMINI_API_KEY is not set` | The variable was set in a different terminal from the one running the server. |
| 502 with Gemini HTTP 404 | The model name is not available. List the models for your key and set `GEMINI_MODEL`. |
| 502 with Gemini HTTP 503 or 429 | Overload or rate limit. Wait and retry, or configure `GEMINI_MODELS` with a fallback. |
| 415 or 400 from PowerShell | `curl` is an alias. Use `curl.exe`, a JSON file created with `[IO.File]::WriteAllText`, and one command per line. |
| Extension shows an old error | Reload the extension, clear its errors, and refresh the web page. |
| Mobile app: network request failed | Use the server's LAN IP or a tunnel URL, not `localhost`, and allow port 8080 in the firewall. |



## Author

OWNER : JAMILA LAAFAOUI , DATA EXCHANGE AND INTEROPERABILITY , M1 WEB INTELLIGENCE & DATA SCIENCE, 
FACULTY OF SCIENCES DHAR EL MEHRAZ, SIDI MOHAMED BEN ABDELLAH UNIVERSITY
