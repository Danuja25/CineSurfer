# CineSurfer

### Local LLM + Web Research

Requirements:
- Docker with Ollama running: `docker run -d -p 11434:11434 ollama/ollama`
- Pull a model: `docker exec -it <container> ollama pull llama3.1:8b`
- Env vars:
  - BRAVE_API_KEY=<your key>   # optional; search disabled if absent
  - TMDB_API_KEY=<your key>    # optional; lookups disabled if absent

Run:
- mvn spring-boot:run

Docker Compose:
- `docker-compose up --build` now brings up the application together with supporting services (MySQL, Redis, Keycloak, Nginx, Prometheus, and Grafana). Keycloak is exposed at http://localhost:8081 for realm administration.

API:
- POST /api/chat
  {
    "message": "Any recent news on <title> or <person>?",
    "movieTitles": ["Dune: Part Two"],
    "personNames": ["Zendaya"]
  }

Response:
{
  "answer": "…summary…",
  "sources": [{"title":"Variety: ...","url":"https://..."}, ...]
}

### Tag-based Recommendations

Place a GloVe embedding file at `src/main/resources/embeddings/glove.6B.100d.txt`. Update `application.properties` with `embeddings.glove.filename` to use a different path.

Example:
```
GET /api/recommendations/42/similar?limit=5&minScore=0.3&sym=true
```

## Postman test suite

Import the collection at `postman/CineSurfer.postman_collection.json` together with the environment file `postman/CineSurfer.postman_environment.json` to exercise the REST API. The environment defines placeholders for the base URL and role-specific bearer tokens so you can authenticate viewer, editor, or admin requests while running the automated tests included with each request.
