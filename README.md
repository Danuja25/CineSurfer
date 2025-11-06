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

Observability:
- Spring Boot Actuator is available at `http://localhost:8080/actuator`. Health (`/actuator/health`) and Prometheus metrics (`/actuator/prometheus`) are exposed by default.
- Logs are emitted in JSON format to the console and to the Kafka topic `application-logs` (see the bundled Kafka broker at `localhost:9092`).
- Prometheus scrapes the application and the Kafka Exporter. Grafana is automatically provisioned with a "CineSurfer Observability" dashboard (under the *CineSurfer* folder) showing chat traffic, request latency, relevancy batch metrics, and Kafka consumer lag. Importing the dashboard manually is as simple as uploading `monitoring/grafana/provisioning/dashboards/cinesurfer-observability.json` if you are using an existing Grafana instance.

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
