# Graph Report - C:\Users\DJ\Documents\CineSurfer  (2026-05-09)

## Corpus Check
- Large corpus: 120 files · ~40,434,307 words. Semantic extraction will be expensive (many Claude tokens). Consider running on a subfolder, or use --no-semantic to run AST-only.

## Summary
- 757 nodes · 972 edges · 70 communities (24 shown, 46 thin omitted)
- Extraction: 77% EXTRACTED · 23% INFERRED · 0% AMBIGUOUS · INFERRED: 222 edges (avg confidence: 0.8)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- [[_COMMUNITY_.getSeries() Module|.getSeries() Module]]
- [[_COMMUNITY_.updateImdbId() Module|.updateImdbId() Module]]
- [[_COMMUNITY_ChatInputSanitizer Module|ChatInputSanitizer Module]]
- [[_COMMUNITY_ChatController Layer|ChatController Layer]]
- [[_COMMUNITY_.getNextEpisodes() Module|.getNextEpisodes() Module]]
- [[_COMMUNITY_LlmProvider Module|LlmProvider Module]]
- [[_COMMUNITY_AuthenticationOptionsRequest Module|AuthenticationOptionsRequest Module]]
- [[_COMMUNITY_FlixController Layer|FlixController Layer]]
- [[_COMMUNITY_CallAdvisor Module|CallAdvisor Module]]
- [[_COMMUNITY_.truncateForLog() Module|.truncateForLog() Module]]
- [[_COMMUNITY_.sanitizeInput() Module|.sanitizeInput() Module]]
- [[_COMMUNITY_GroqProperties Module|GroqProperties Module]]
- [[_COMMUNITY_CineSurferApplication Module|CineSurferApplication Module]]
- [[_COMMUNITY_CastController Layer|CastController Layer]]
- [[_COMMUNITY_.validateUrlForFetch() Module|.validateUrlForFetch() Module]]
- [[_COMMUNITY_SurferProps Module|SurferProps Module]]
- [[_COMMUNITY_AuthController Layer|AuthController Layer]]
- [[_COMMUNITY_FlixControllerIT Layer|FlixControllerIT Layer]]
- [[_COMMUNITY_.scrub() Module|.scrub() Module]]
- [[_COMMUNITY_UserController Layer|UserController Layer]]
- [[_COMMUNITY_PathNormalizerTest.java Testing|PathNormalizerTest.java Testing]]
- [[_COMMUNITY_TagService Logic|TagService Logic]]
- [[_COMMUNITY_KafkaConfig Setup|KafkaConfig Setup]]
- [[_COMMUNITY_FlixMetrics Module|FlixMetrics Module]]
- [[_COMMUNITY_Jwt Module|Jwt Module]]
- [[_COMMUNITY_FavouriteController Layer|FavouriteController Layer]]
- [[_COMMUNITY_TagController Layer|TagController Layer]]
- [[_COMMUNITY_DatabaseHealthIndicator Module|DatabaseHealthIndicator Module]]
- [[_COMMUNITY_LlmProvider Module|LlmProvider Module]]
- [[_COMMUNITY_WatchListService Logic|WatchListService Logic]]
- [[_COMMUNITY_MySQL Datasource Module|MySQL Datasource Module]]
- [[_COMMUNITY_ApiKeyPresentCondition Module|ApiKeyPresentCondition Module]]
- [[_COMMUNITY_ExperimentalTests Testing|ExperimentalTests Testing]]
- [[_COMMUNITY_WatchListServiceTest Logic|WatchListServiceTest Logic]]
- [[_COMMUNITY_WatchListController Layer|WatchListController Layer]]
- [[_COMMUNITY_ServletInitializer Module|ServletInitializer Module]]
- [[_COMMUNITY_CacheConfig Setup|CacheConfig Setup]]
- [[_COMMUNITY_PasskeyCredentialEntity Module|PasskeyCredentialEntity Module]]
- [[_COMMUNITY_ApiKeyLoggingFilter Module|ApiKeyLoggingFilter Module]]
- [[_COMMUNITY_MovieDatasources.java Module|MovieDatasources.java Module]]
- [[_COMMUNITY_JacksonConfig Setup|JacksonConfig Setup]]
- [[_COMMUNITY_OpenApiConfig Setup|OpenApiConfig Setup]]
- [[_COMMUNITY_TransactionConfig Setup|TransactionConfig Setup]]
- [[_COMMUNITY_WebClientConfig Setup|WebClientConfig Setup]]
- [[_COMMUNITY_OutboxRepository Data Access|OutboxRepository Data Access]]
- [[_COMMUNITY_TmdbExternalIdsResponse Module|TmdbExternalIdsResponse Module]]
- [[_COMMUNITY_Episode Module|Episode Module]]
- [[_COMMUNITY_FlixEvent Module|FlixEvent Module]]
- [[_COMMUNITY_TestSecurityConfig Setup|TestSecurityConfig Setup]]
- [[_COMMUNITY_CastControllerTest Layer|CastControllerTest Layer]]
- [[_COMMUNITY_FileServiceTest Logic|FileServiceTest Logic]]
- [[_COMMUNITY_Constants Module|Constants Module]]
- [[_COMMUNITY_MDBListConstants Module|MDBListConstants Module]]
- [[_COMMUNITY_TmdbProperties Module|TmdbProperties Module]]
- [[_COMMUNITY_OutboxEvent Module|OutboxEvent Module]]
- [[_COMMUNITY_NextEpisodeInfo Module|NextEpisodeInfo Module]]
- [[_COMMUNITY_OnCreate.java Module|OnCreate.java Module]]
- [[_COMMUNITY_OnUpdate.java Module|OnUpdate.java Module]]
- [[_COMMUNITY_CineSurferApplicationTests Testing|CineSurferApplicationTests Testing]]
- [[_COMMUNITY_FlixMapperTest Testing|FlixMapperTest Testing]]
- [[_COMMUNITY_DenyByDefaultForceBrowsingTest Testing|DenyByDefaultForceBrowsingTest Testing]]
- [[_COMMUNITY_Bucket4j Rate Limiting Module|Bucket4j Rate Limiting Module]]
- [[_COMMUNITY_JDWP Protocol Module|JDWP Protocol Module]]

## God Nodes (most connected - your core abstractions)
1. `FlixService` - 26 edges
2. `ChatSecurityConfig` - 21 edges
3. `GroqProperties` - 19 edges
4. `SurferProps` - 15 edges
5. `RateLimitRetryService` - 14 edges
6. `PiiScrubAdvisorTest` - 14 edges
7. `CastService` - 13 edges
8. `FlixController` - 12 edges
9. `PathNormalizerTest` - 12 edges
10. `GroqLlmProvider` - 11 edges

## Surprising Connections (you probably didn't know these)
- `CineSurfer System` --references--> `MySQL Datasource`  [INFERRED]
  README.md → src/main/resources/application-dev.yml
- `Server-Sent Events Telemetry` --conceptually_related_to--> `CineSurfer System`  [INFERRED]
  src/main/resources/static/telemetry-demo.html → README.md
- `CineSurfer System` --references--> `IMDb API`  [EXTRACTED]
  README.md → src/main/resources/Sources.txt
- `Flix Entity Table` --shares_data_with--> `MySQL Datasource`  [INFERRED]
  src/main/resources/db/changelog/generated-baseline.yaml → src/main/resources/application-dev.yml
- `Transactional Outbox Pattern` --implements--> `MySQL Datasource`  [EXTRACTED]
  src/main/resources/db/changelog/changelog-003-create-outbox-events.yaml → src/main/resources/application-dev.yml

## Communities (70 total, 46 thin omitted)

### Community 0 - ".getSeries() Module"
Cohesion: 0.06
Nodes (12): FileNameParser, hasTitle(), hasYear(), FileNameParserTest, InvalidInput, NonEnglishTitles, NumericTitles, PathParsing (+4 more)

### Community 1 - ".updateImdbId() Module"
Cohesion: 0.06
Nodes (6): SearchResult, TmdbSearchResponse, FlixService, FlixServiceTest, RelevancyPersistenceService, MovieTools

### Community 2 - "ChatInputSanitizer Module"
Cohesion: 0.07
Nodes (8): ChatInputSanitizer, ChatInputSanitizerTest, EnhancedOutputSanitization, OutputSanitization, ResponseTruncation, OutputGuardrailAdvisorTest, OutputSanitization, SystemPromptLeakageDetection

### Community 3 - "ChatController Layer"
Cohesion: 0.07
Nodes (5): ChatController, ChatBotService, ChatRateLimiter, ChatRateLimiterTest, ChatSecurityConfig

### Community 4 - ".getNextEpisodes() Module"
Cohesion: 0.08
Nodes (10): MovieResult, PersonResult, TmdbFindResponse, TvEpisodeResult, TvResult, TvSeasonResult, FavouriteService, NextEpisodeService (+2 more)

### Community 5 - "LlmProvider Module"
Cohesion: 0.08
Nodes (6): LlmProvider, NoOpLlmProvider, RecommendationExplanationService, RelevancyService, RecommendationController, RecommendationControllerTest

### Community 6 - "AuthenticationOptionsRequest Module"
Cohesion: 0.09
Nodes (8): AuthenticationOptionsRequest, AuthenticationVerifyRequest, RegistrationOptionsRequest, RegistrationVerifyRequest, WebAuthnController, PasskeyCredentialRepository, JwtTokenProvider, WebAuthnService

### Community 7 - "FlixController Layer"
Cohesion: 0.07
Nodes (5): FlixController, FlixConsumer, FlixKafkaTest, FlixProducer, FlixControllerTest

### Community 8 - "CallAdvisor Module"
Cohesion: 0.08
Nodes (5): CallAdvisor, InputSanitizationAdvisor, OutputGuardrailAdvisor, PiiScrubAdvisor, TokenBudgetAdvisor

### Community 9 - ".truncateForLog() Module"
Cohesion: 0.11
Nodes (5): SecureLogging, PromptInjectionAdvisor, Detection, NoFalsePositives, PromptInjectionAdvisorTest

### Community 10 - ".sanitizeInput() Module"
Cohesion: 0.13
Nodes (6): InputSanitization, EdgeCases, ExcessiveWhitespace, InputSanitizationAdvisorTest, NullByteStripping, UnicodeDirectionOverrides

### Community 12 - "CineSurferApplication Module"
Cohesion: 0.16
Nodes (3): CineSurferApplication, CommandLineRunner, RateLimitRetryService

### Community 16 - "AuthController Layer"
Cohesion: 0.13
Nodes (8): AuthController, AuthenticationException, KeycloakTokenResponse, LoginRequest, LogoutRequest, RefreshRequest, TokenResponse, RuntimeException

### Community 24 - "Jwt Module"
Cohesion: 0.25
Nodes (3): Jwt, WebAuthnProperties, SecurityConfig

### Community 27 - "DatabaseHealthIndicator Module"
Cohesion: 0.38
Nodes (3): DatabaseHealthIndicator, ImdbHealthIndicator, HealthIndicator

### Community 30 - "MySQL Datasource Module"
Cohesion: 0.29
Nodes (7): MySQL Datasource, Flix Entity Table, Transactional Outbox Pattern, CineSurfer System, Spring Boot Framework, IMDb API, Server-Sent Events Telemetry

### Community 31 - "ApiKeyPresentCondition Module"
Cohesion: 0.4
Nodes (3): ApiKeyPresentCondition, OpenAiConditionalConfig, SpringBootCondition

## Knowledge Gaps
- **38 isolated node(s):** `Constants`, `MDBListConstants`, `TmdbProperties`, `WebAuthnProperties`, `LoginRequest` (+33 more)
  These have ≤1 connection - possible missing edges or undocumented components.
- **46 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `ChatSecurityConfig` connect `ChatController Layer` to `CallAdvisor Module`, `.truncateForLog() Module`, `ChatInputSanitizer Module`, `.validateUrlForFetch() Module`?**
  _High betweenness centrality (0.122) - this node is a cross-community bridge._
- **Why does `ChatInputSanitizer` connect `ChatInputSanitizer Module` to `.truncateForLog() Module`, `.sanitizeInput() Module`, `.validateUrlForFetch() Module`?**
  _High betweenness centrality (0.109) - this node is a cross-community bridge._
- **Why does `empty()` connect `.getNextEpisodes() Module` to `.getSeries() Module`?**
  _High betweenness centrality (0.095) - this node is a cross-community bridge._
- **What connects `Constants`, `MDBListConstants`, `TmdbProperties` to the rest of the system?**
  _38 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `.getSeries() Module` be split into smaller, more focused modules?**
  _Cohesion score 0.06 - nodes in this community are weakly interconnected._
- **Should `.updateImdbId() Module` be split into smaller, more focused modules?**
  _Cohesion score 0.06 - nodes in this community are weakly interconnected._
- **Should `ChatInputSanitizer Module` be split into smaller, more focused modules?**
  _Cohesion score 0.07 - nodes in this community are weakly interconnected._