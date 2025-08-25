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
