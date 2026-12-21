# 🍳 KitchenMate

Snap a photo of your fridge or pantry (or type your ingredients) and KitchenMate suggests recipes you can cook right now.
Open source, self-hosted, and your data stays on your machine.

## Quick start

You need [Docker](https://docs.docker.com/get-docker/) with Docker Compose.

```bash
git clone https://github.com/<your-username>/kitchenmate.git
cd kitchenmate
cp .env.example .env        # then put your API key in .env
docker compose up --build
```

Open <http://localhost:3000>.

That's it: Postgres, the Spring Boot API and the React UI all start together.
Your saved recipes live in a Docker volume and survive restarts.

## Choosing an LLM provider

Set these in `.env`:

| Provider | `LLM_PROVIDER` | Needs `LLM_API_KEY` | Default model |
|---|---|---|---|
| Anthropic (default) | `anthropic` | yes | `claude-sonnet-5-5` |
| OpenAI | `openai` | yes | `gpt-4o-mini` |
| Ollama (fully local) | `ollama` | no | `llama3.1` |

Override the model with `LLM_MODEL`. For Ollama, run it on your host machine
(`ollama serve`); the backend reaches it at `http://host.docker.internal:11434/v1`
unless you set `LLM_BASE_URL`.

### Photos need a vision model

Reading ingredients from a photo uses `LLM_VISION_MODEL`. With Anthropic and OpenAI it defaults to
the same model as `LLM_MODEL`. With Ollama it defaults to `llama3.2-vision`, so pull it once:

```bash
ollama pull llama3.2-vision
```

Any other Ollama vision model works too (set its exact name in `LLM_VISION_MODEL`).
Photos are resized in your browser and sent only to the provider you configured.

If no key is configured, the UI shows a banner telling you what to fix.
After editing `.env`, apply changes with `docker compose up -d`.

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `LLM_PROVIDER` | `anthropic` | `anthropic`, `openai` or `ollama` |
| `LLM_API_KEY` | empty | Provider API key |
| `LLM_MODEL` | provider default | Model name |
| `LLM_VISION_MODEL` | provider default | Model used to read ingredients from photos |
| `LLM_BASE_URL` | provider default | API base URL (any OpenAI-compatible server works with `openai`) |
| `KITCHENMATE_PORT` | `3000` | Port for the web UI |
| `DB_PASSWORD` | `kitchenmate` | Postgres password |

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

## Development

```bash
# Backend (needs Java 21 and a Postgres on localhost:5432)
cd backend && mvn spring-boot:run

# Frontend (proxies /api to localhost:8080)
cd frontend && npm install && npm run dev
```

Run backend tests with `mvn test`.

## Contributing

Issues and pull requests are welcome. Ideas: photo-to-ingredients, meal planning,
grocery lists, more providers.

## License

MIT
