# Darija Translation Ecosystem

A multi-client enterprise translation platform that converts English text into Moroccan Darija. Powered by a Java Jakarta EE backend (Grizzly/Jersey) supporting dynamic dual-LLM switching (**Google Gemini API** and **Local Ollama `qwen2.5:3b`**), Basic Authentication, CORS policies, and an in-memory `ConcurrentHashMap` cache.

---

## 🏛 System Architecture

```
                      ┌────────────────────────────────────────┐
                      │              Client Tier               │
                      │ ┌────────────────┐ ┌─────────────────┐ │
                      │ │ Chrome         │ │ Python CLI      │ │
                      │ │ Extension      │ │                 │ │
                      │ └───────┬────────┘ └────────┬────────┘ │
                      │ ┌───────┴────────┐ ┌────────┴────────┐ │
                      │ │ PHP Web App    │ │ React Native    │ │
                      │ │                │ │ (Expo) App      │ │
                      │ └───────┬────────┘ └────────┬────────┘ │
                      └─────────┼───────────────────┼──────────┘
                                │ HTTP POST         │ (Basic Auth)
                                ▼                   ▼
                   ┌───────────────────────────────────────────┐
                   │    Backend Server (Grizzly / Jersey)      │
                   │  ┌────────────┐          ┌─────────────┐  │
                   │  │ AuthFilter │ ───────► │ CorsFilter  │  │
                   │  └────────────┘          └──────┬──────┘  │
                   │                                 ▼         │
                   │                      ┌──────────────────┐ │
                   │                      │TranslateResource │ │
                   │                      └────────┬─────────┘ │
                   │                               │           │
                   │                     ┌─────────┴─────────┐ │
                   │                     │ In-Memory Cache   │ │
                   │                     └─────────┬─────────┘ │
                   └───────────────────────────────┼───────────┘
                                                   │
                       ┌───────────────────────────┴───────────────────────────┐
                       ▼                                                       ▼
          ┌─────────────────────────┐                             ┌─────────────────────────┐
          │ Gemini API (Cloud)      │                             │ Ollama qwen2.5:3b       │
          │ (LLM_PROVIDER=gemini)   │                             │ (LLM_PROVIDER=ollama)   │
          └─────────────────────────┘                             └─────────────────────────┘
```

---

## Features

* **Multi-Provider LLM Engine:** Seamlessly switch between Google Gemini API and a local Ollama model via environment variables.
* **In-Memory Caching (Extra #1):** Thread-safe `ConcurrentHashMap` cache inside `TranslateResource` to instantly return repeated translations without hitting the LLM (`"cached": true`).
* **Cross-Client Parity:**
    * **Chrome Extension:** Context-menu selection translation with Web Speech Synthesis (TTS).
    * **Python CLI:** Command-line argument and interactive terminal mode.
    * **PHP Web App:** Lightweight web-based user interface.
    * **React Native (Expo) App:** Mobile application for iOS and Android.
* **Security & UTF-8 Encoding:** Enforced Basic Authentication (`AuthFilter`), CORS response headers (`CorsFilter`), and strict UTF-8 payload parsing.

---

## Prerequisites

* **Java JDK 17+** & **Maven 3.8+**
* **Python 3.8+** (`pip install requests`)
* **PHP 8.0+**
* **Node.js 18+** & **npm** (for Expo mobile app)
* **Ollama** (optional for local LLM fallback: `ollama run qwen2.5:3b`)

---

##  Environment Variables

| Variable | Default Value | Description |
| :--- | :--- | :--- |
| `LLM_PROVIDER` | `gemini` | Target backend provider (`gemini` or `ollama`). |
| `GEMINI_API_KEY` | *None* | Required API key when `LLM_PROVIDER=gemini`. |
| `GEMINI_MODEL` | `gemini-4-hydrogen` | Model version for Gemini API calls. |
| `API_USER` | `admin` | Username for HTTP Basic Authentication. |
| `API_PASS` | `change-me` | Password for HTTP Basic Authentication. |

---

##  Building & Running the Server

### 1. Compile the Backend
```powershell
cd server
mvn clean package
```

### 2. Launch Server in Gemini Mode
```powershell
$env:LLM_PROVIDER = "gemini"
$env:GEMINI_API_KEY = "YOUR_GEMINI_API_KEY"
$env:API_USER = "admin"
$env:API_PASS = "change-me"

java -Dfile.encoding=UTF-8 -jar target\translator.jar
```

### 3. Launch Server in Ollama Local Mode
```powershell
$env:LLM_PROVIDER = "ollama"
$env:API_USER = "admin"
$env:API_PASS = "change-me"

java -Dfile.encoding=UTF-8 -jar target\translator.jar
```

---

##  REST API Endpoint Specification

* **Endpoint:** `POST /api/translate`
* **Headers:**
    * `Authorization: Basic <Base64(user:pass)>`
    * `Content-Type: application/json; charset=utf-8`

### Sample Request Payload
```json
{
  "text": "Where is the train station?"
}
```

### Sample Response Payload (First Call - Cache Miss)
```json
{
  "translation": "فين كاينة محطة الترين؟",
  "cached": false
}
```

### Sample Response Payload (Second Call - Cache Hit)
```json
{
  "translation": "فين كاينة محطة الترين؟",
  "cached": true
}
```

---

##  Client Guide

### 1. Python CLI Client (`client.py`)
```powershell
# Command-line argument mode
python client.py "Where is the train station?"

# Interactive prompt mode
python client.py
```

### 2. PHP Web Client (`index.php`)
```powershell
php -S localhost:8000
# Open http://localhost:8000 in your browser
```

### 3. React Native Mobile App (`mobile/`)
```powershell
cd mobile
npm install
npx expo start
```

### 4. Chrome Extension (`extension/`)
1. Open Google Chrome and navigate to `chrome://extensions/`.
2. Toggle **Developer mode** in the top right.
3. Click **Load unpacked** and select the `extension/` directory.

---

##  Repository Directory Structure

```
darija-translator/
├── docs/                      # PlantUML diagrams and generated images
│   ├── class_diagram.puml
│   ├── class_diagram.png
│   ├── deployment_diagram.puml
│   └── deployment_diagram.png
├── extension/                 # Chrome extension manifest & scripts
├── mobile/                    # React Native Expo project
├── server/                    # Jakarta EE backend server (Grizzly/Jersey)
│   ├── src/
│   └── pom.xml
├── client.py                  # Python CLI implementation
├── index.php                  # PHP web app implementation
└── README.md                  # System documentation
```
## Testing

### Server and endpoint
![Health check](docs/screenshots/01-health-check.png)
![Valid request (cURL)](docs/screenshots/02-curl-valid-200.png)
![Valid request (Postman)](docs/screenshots/04-postman-valid-200.png)

### Error handling
![Empty text returns 400 (cURL)](docs/screenshots/03-curl-empty-400.png)
![Empty text returns 400 (Postman)](docs/screenshots/05-postman-empty-400.png)
![Invalid JSON returns 400](docs/screenshots/06-postman-invalid-json-400.png)

### Basic authentication
No credentials: 401. Wrong password: 401. Correct credentials: 200.
![Auth: 401, 401, 200](docs/screenshots/07-auth-401-401-200.png)

### CORS preflight
![CORS preflight](docs/screenshots/08-cors-preflight.png)

### Local model (Ollama) comparison
![Ollama result](docs/screenshots/09-ollama-result.png)

## Client Guide

### 1. Python CLI
python client-python/translate_client.py "Where is the train station?"
![Python client](docs/screenshots/10-python-client.png)

### 2. PHP web client
php -S localhost:8000
![PHP client](docs/screenshots/11-php-client.png)

### 3. Chrome extension
(load unpacked steps)
![Context menu](docs/screenshots/12-extension-menu.png)


### 4. React Native app
![Mobile app](docs/screenshots/13-mobile-app.png)