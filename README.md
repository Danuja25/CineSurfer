# CineSurfer (movie-library microservice)

This repository contains the `movie-library` microservice of the CineSurfer ecosystem. It provides the core User Interface concepts: the REST API for movie exploration, searching, tag-based recommendations, and the LLM Chatbot experience.

## Architecture Diagram

```mermaid
flowchart TD
    %% Define Styles
    classDef client fill:#f9f,stroke:#333,stroke-width:2px;
    classDef proxy fill:#fcf,stroke:#333,stroke-width:2px;
    classDef service fill:#bbf,stroke:#333,stroke-width:2px;
    classDef db fill:#bfb,stroke:#333,stroke-width:2px;
    classDef external fill:#fbf,stroke:#333,stroke-width:2px;
    classDef library fill:#eee,stroke:#999,stroke-width:2px,stroke-dasharray: 5 5;

    %% Client and Ingress
    A[Frontend UI / Client]:::client -->|HTTP / WS| B(NGINX Ingress Controller):::proxy
    
    %% NGINX Routing
    B -->|/api/mapping/* \n /ws/mapping/*| C[movies-synchronizer\nPort 8081]:::service
    B -->|/api/* \n /ws/*| D[movie-library\nPort 8080]:::service

    %% Shared Library
    subgraph "Java Dependencies"
        E((cinesurfer-commons\nShared Models, DTOs, Config)):::library
    end
    C -.->|Maven Dependency| E
    D -.->|Maven Dependency| E

    %% Microservices and their components
    subgraph "movies-synchronizer"
        C1(Local File Scanner)
        C2(IMDb / TMDb Crawlers)
        C3(LLM Metadata Extractor)
        C4(Relevancy Calculator)
        C --- C1 & C2 & C3 & C4
    end

    subgraph "movie-library"
        D1(Flix & Cast API)
        D2(Recommendations UI)
        D3(LLM Chatbot)
        D --- D1 & D2 & D3
    end

    %% Infrastructure
    F[(Relational DB\nPostgreSQL/MySQL)]:::db
    G[(Redis Cache)]:::db
    H[Kafka / Metrics]:::db

    %% Database Connections
    C -->|Read/Write| F
    D -->|Read/Write| F
    D -->|Cache| G
    C -->|Logs/Events| H
    D -->|Logs/Events| H

    %% External APIs
    I[Groq LLM API]:::external
    J[TMDb / IMDb]:::external
    
    C3 -->|Enrichment| I
    D3 -->|Chat| I
    C2 -->|Scraping| J
    D -->|Find IDs| J
```

## Key Features

* **Interactive LLM Chatbot**: Powered by the Groq API (or configurable LLM providers), providing contextual movie research, streaming recommendations, and autonomous internet searches.
* **Tag-Based Recommendations**: Fast, reliable content discovery driven by pre-computed GloVe embeddings and similarity matrices.
* **Observability**: Fully instrumented with Spring Boot Actuator, Prometheus metrics, and JSON-based logging over Kafka.

---

## Configuration & Local Development

To run this microservice locally, configure the following environment variables defining your external dependencies:

```bash
export GROQ_API_KEY="your_groq_api_key"        # Required: enables the LLM chatbot
export BRAVE_API_KEY="your_brave_api_key"      # Optional: enables real-time web search for the chatbot
export TMDB_API_KEY="your_tmdb_api_key"        # Optional: enables external movie lookups
```

Start the application with standard Maven commands. It will bind to port `8080` by default.

```bash
mvn spring-boot:run
```

Ensure that your unified backing services (PostgreSQL, Redis, Kafka) are running. See the `deployment/` directory in the `cinesurfer-commons` repository for full Docker Compose and Minikube instructions.

### Tag-Based Recommendations

To populate the semantic recommendation matrix, place your GloVe embeddings dataset file at:
`src/main/resources/embeddings/glove.6B.100d.txt`

*(You can override this path by setting the `embeddings.glove.filename` property inside `application.yml`.)*

---

## Observability

The service utilizes a robust observability stack for production insights:
* **Metrics**: Available at `http://localhost:8080/actuator/prometheus`.
* **Logging**: Emitted in standard JSON and dispatched asynchronously to the `application-logs` Kafka topic.
* **Grafana Dashboards**: Contains a bundled "CineSurfer Observability" configuration detailing API latency, LLM token efficiency, and Kafka lags. Import `cinesurfer-observability.json` from the `cinesurfer-commons/monitoring` folder into any Grafana instance.

---

## API Reference

A fully localized Swagger UI representation of the API is available when running locally at:
`http://localhost:8080/swagger-ui/index.html`

### Chatbot Operations
`POST /api/chat`

*Submit questions contextualized by selected movie titles or cast members.*

**Example Payload:**
```json
{
  "message": "Any recent news on Dune or Zendaya?",
  "movieTitles": ["Dune: Part Two"],
  "personNames": ["Zendaya"]
}
```

**Example Response:**
```json
{
  "answer": "Zendaya recently attended the premiere of Dune: Part Two in London...",
  "sources": [
    {"title": "Variety", "url": "https://variety.com/..."}
  ]
}
```

### Content Recommendations
`GET /api/recommendations/{flixId}/similar`

*Retrieve a list of structurally and semantically similar media based on shared metadata.*
Query Parameters: `limit=5`, `minScore=0.3`, `sym=true`

---

## Quality Assurance & Testing

A comprehensive automated Postman test suite validates the REST API's behavior against RBAC security settings.
1. Import `postman/CineSurfer.postman_collection.json`.
2. Import the environment bindings `postman/CineSurfer.postman_environment.json`.
3. Environment variables define role-specific Bearer tokens, isolating testing flows across standard Viewers, Editors, and Administrators automatically.
