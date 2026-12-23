# 🍳 KitchenMate

## Description 
Snap a photo of your fridge or pantry (or type your ingredients) and KitchenMate suggests recipes you can cook right now.
Open source, self-hosted, and your data stays on your machine.

## Screenshots
![img.png](img.png)
![img_1.png](img_1.png)
![img_2.png](img_2.png)

## Prerequisites

| You need | Why | Check it |
|---|---|---|
| [Git](https://git-scm.com/downloads) | to clone the repo | `git --version` |
| [Docker Desktop](https://www.docker.com/products/docker-desktop/) (Windows, macOS) or [Docker Engine + Compose plugin](https://docs.docker.com/engine/install/) (Linux) | runs the whole app | `docker --version` and `docker compose version` |
| An LLM: an API key **or** [Ollama](https://ollama.com/download) | generates the recipes | see [Choose your LLM](#choose-your-llm) |
| Free port `3000` | the web UI (change with `KITCHENMATE_PORT`) | |

Notes:

- **Docker Desktop must be running** before you start (look for the whale icon). On Windows it uses the WSL 2 backend, which the installer sets up.
- You do **not** need Java or Node installed. Docker builds everything.
- Using Ollama? Plan for roughly 16 GB of RAM and about 15 GB of free disk for the models. A GPU makes it much faster, but isn't required.

## Quick start

```bash
git clone https://github.com/aishuarya/kitchenmate.git
cd kitchenmate
cp .env.example .env        # then edit .env (see "Choose your LLM" below)
docker compose up --build
```

Open <http://localhost:3000>.

The first build takes a few minutes while Docker downloads images and dependencies.
Postgres, the Spring Boot API and the React UI start together, and your saved recipes live
in a Docker volume, so they survive restarts.

To stop it: `docker compose down` (add `-v` to also delete saved recipes).

## Choose your LLM

KitchenMate needs a language model. Pick **one** option and set it in `.env`.

### Option A: Anthropic or OpenAI (hosted, needs an API key)

1. Create an API key:
   - Anthropic: [console.anthropic.com](https://console.anthropic.com/) (add billing credit first)
   - OpenAI: [platform.openai.com/api-keys](https://platform.openai.com/api-keys)
2. Put it in `.env`:

```env
# Anthropic (default)
LLM_PROVIDER=anthropic
LLM_API_KEY=your-key-here

# or OpenAI
# LLM_PROVIDER=openai
# LLM_API_KEY=your-key-here
```

Both support photos with no extra setup. Hosted models are also much faster than local ones.

### Option B: Ollama (free, runs on your computer)

1. **Install Ollama** from [ollama.com/download](https://ollama.com/download) and make sure it is running.
   Check with `curl http://localhost:11434`, which should answer `Ollama is running`.
   If it says the port is already in use when you run `ollama serve`, Ollama is already running and you can skip that step.
2. **Pull the models** (one-time download):

```bash
ollama pull llama3.1              # recipes, about 5 GB
ollama pull llama3.2-vision       # reading ingredients from photos, about 8 GB (skip if you only type ingredients)
ollama list                       # confirm both are there
```

3. **Configure `.env`:**

```env
LLM_PROVIDER=ollama
LLM_API_KEY=
```

Leave `LLM_MODEL` and `LLM_VISION_MODEL` empty to use the defaults above, or set the exact names
shown by `ollama list` (including tags like `:8b`) to use other models.

4. **Start KitchenMate:** `docker compose up --build`

The backend reaches Ollama on your computer at `http://host.docker.internal:11434/v1`.

**Linux only:** Ollama listens on `127.0.0.1` by default, which Docker containers can't reach.
Make it listen on all interfaces, then restart it:

```bash
sudo systemctl edit ollama
# add these two lines, save, then:
#   [Service]
#   Environment="OLLAMA_HOST=0.0.0.0"
sudo systemctl restart ollama
```

**Local-model tips:**

- The first request is slow while the model loads into memory. Later ones are faster.
- Photo reading is the heaviest step. On a CPU-only machine it can take a minute or more
  (raise `LLM_TIMEOUT_SECONDS` if it times out).
- Very small models sometimes return malformed output. If you see "unreadable format", try a larger model.
- `ollama ps` shows what is loaded and whether it runs on the GPU or CPU.

After editing `.env`, apply changes with `docker compose up -d`.
If the UI shows a banner about a missing API key, the provider in `.env` is not configured yet.

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `LLM_PROVIDER` | `anthropic` | `anthropic`, `openai` or `ollama` |
| `LLM_API_KEY` | empty | Provider API key (not needed for Ollama) |
| `LLM_MODEL` | provider default | Model for recipes (`claude-sonnet-5-5`, `gpt-4o-mini` or `llama3.1`) |
| `LLM_VISION_MODEL` | provider default | Model for photos (same as `LLM_MODEL`, or `llama3.2-vision` on Ollama) |
| `LLM_TIMEOUT_SECONDS` | `600` | How long to wait for the model (raise for slow local models) |
| `LLM_BASE_URL` | provider default | API base URL (any OpenAI-compatible server works with `openai`) |
| `KITCHENMATE_PORT` | `3000` | Port for the web UI |
| `DB_PASSWORD` | `kitchenmate` | Postgres password |

## Troubleshooting

| Problem | Fix |
|---|---|
| `Cannot connect to the Docker daemon` | Start Docker Desktop and wait until it says it is running. |
| `model 'llama3.1' not found` | Run `ollama pull llama3.1`, or set `LLM_MODEL` to a name from `ollama list`. |
| `Request timed out` | The model is slow. Raise `LLM_TIMEOUT_SECONDS`, use a smaller model, or check `ollama ps`. |
| Connection refused to `host.docker.internal:11434` | Ollama isn't running, or (Linux) isn't listening on `0.0.0.0`. See the Linux note above. |
| `port is already allocated` | Something else uses port 3000. Set `KITCHENMATE_PORT=3001` in `.env`. |
| UI looks old after an update | Rebuild with `docker compose build --no-cache`, then `docker compose up -d`, and hard-refresh the browser. |
| Need to see what happened | `docker compose logs -f backend` |

## Recipe images

Recipe cards show an illustrative photo looked up in your browser from TheMealDB, then Wikipedia,
using a dish name the model suggests. These are stock photos of the dish type, not of your exact recipe.
If neither site has a match, or you're offline, the card shows a placeholder. No keys are needed.

## Architecture

```
browser ──► frontend (nginx, React) ──/api──► backend (Spring Boot) ──► db (Postgres)
                                                  │
                                                  └──► LLM provider (Anthropic / OpenAI / Ollama)
```

- `backend/` Spring Boot 3, Java 21. Providers implement the small `LlmProvider` interface, so adding one is a single class.
- `frontend/` React + Vite, served by nginx, which also proxies `/api` to the backend.
- `docker-compose.yml` wires the three services together.

Photos are resized in your browser and sent only to the LLM provider you configured.

## Development

```bash
# Backend (needs Java 21 and a Postgres on localhost:5432)
cd backend && mvn spring-boot:run

# Frontend (proxies /api to localhost:8080)
cd frontend && npm install && npm run dev
```

Run backend tests with `mvn test`.

## Contributing

Issues and pull requests are welcome. Ideas: meal planning, grocery lists,
dietary profiles, more providers.

