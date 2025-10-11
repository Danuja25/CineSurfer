# Rate Limiting Implementation Guide

## Overview

CineSurfer implements comprehensive rate limiting for external API calls to prevent overwhelming third-party services and avoid getting blocked.

## Features

- **Token Bucket Algorithm**: Uses Bucket4j for efficient, thread-safe rate limiting
- **Per-Host Configuration**: Different rate limits for different services (IMDb, YTS, etc.)
- **Burst Capacity**: Allows short bursts of requests while maintaining average rate
- **Wait Mode**: Can wait for tokens instead of failing immediately
- **Automatic Retry**: Exponential backoff retry logic for rate-limited operations
- **Monitoring**: Prometheus metrics and REST endpoints for observability
- **Thread-Safe**: Concurrent request handling without race conditions

## Configuration

### Application Properties

```yaml
cinesurfer:
  rate-limiting:
    imdb:
      requests-per-minute: 10        # Base rate limit
      burst-capacity: 5              # Allow 5 immediate requests
      use-wait: true                 # Wait for token availability
      wait-duration-seconds: 30      # Max wait time
    yts:
      requests-per-minute: 20
      burst-capacity: 10
  processing:
    retry-attempts: 3                # Number of retry attempts
    retry-delay: 5000                # Initial retry delay (ms)
```

### Environment Variables

```bash
# Docker/Production
RATE_LIMIT_IMDB_RPM=10
RATE_LIMIT_IMDB_BURST=5
RATE_LIMIT_YTS_RPM=20
RATE_LIMIT_YTS_BURST=10
```

## Usage Examples

### Basic Usage

```java
@Service
public class MyService {
    private final RateLimitingService rateLimitingService;
    
    public void fetchImdbData() {
        if (!rateLimitingService.tryConsume("imdb.com")) {
            throw new RateLimitExceededException("Rate limit exceeded");
        }
        // Proceed with API call
    }
}
```

### With Wait

```java
public void fetchImdbDataWithWait() {
    if (!rateLimitingService.tryConsumeWithWait("imdb.com", Duration.ofSeconds(30))) {
        throw new RateLimitExceededException("Rate limit exceeded after waiting");
    }
    // Proceed with API call
}
```

### With Retry Logic

```java
@Service
public class MyService {
    private final RateLimitRetryService retryService;
    
    public Optional<String> findImdbId(Flix flix) {
        return retryService.executeWithImdbRetry(
            () -> crawler.findImdbId(flix),
            "Find IMDb ID for " + flix.getName()
        );
    }
}
```

## Monitoring

### REST Endpoints

```bash
# Get rate limit status for all hosts
GET /api/v1/rate-limits/status

# Get status for specific host
GET /api/v1/rate-limits/status/imdb.com

# Reset rate limiter (admin only)
POST /api/v1/rate-limits/reset/imdb.com

# Reset all rate limiters
POST /api/v1/rate-limits/reset
```

### Prometheus Metrics

```
# Number of rate limit hits
cinesurfer_rate_limit_hits{host="imdb.com"}

# Total requests made
cinesurfer_requests_total{host="imdb.com"}

# Available tokens in rate limiter
cinesurfer_rate_limit_available_tokens{host="imdb.com"}
```

### Grafana Dashboard Queries

```promql
# Rate of requests
rate(cinesurfer_requests_total[5m])

# Rate limit hit percentage
rate(cinesurfer_rate_limit_hits[5m]) / rate(cinesurfer_requests_total[5m]) * 100

# Available tokens over time
cinesurfer_rate_limit_available_tokens
```

## How It Works

### Token Bucket Algorithm

1. **Bucket**: Holds a maximum number of tokens (burst capacity)
2. **Refill**: Tokens are added at a constant rate (requests per minute)
3. **Consumption**: Each request consumes one token
4. **Blocking**: When empty, requests wait or fail based on configuration

```
Burst Capacity: 5 tokens
Refill Rate: 10 tokens/minute (1 token every 6 seconds)

Time    Tokens  Action
0s      5       ✓ Request 1 (4 left)
0s      4       ✓ Request 2 (3 left)
0s      3       ✓ Request 3 (2 left)
0s      2       ✓ Request 4 (1 left)
0s      1       ✓ Request 5 (0 left)
0s      0       ✗ Request 6 (rate limited)
6s      1       ✓ Request 6 (refilled)
```

### Retry Strategy

Exponential backoff with jitter:
- **Attempt 1**: Immediate
- **Attempt 2**: Wait 5 seconds
- **Attempt 3**: Wait 10 seconds
- **Attempt 4**: Wait 20 seconds (capped at 50 seconds)

## Best Practices

### 1. Use Wait Mode for Critical Operations

```java
// For important operations, wait for token
rateLimitingService.tryConsumeWithWait("imdb.com", Duration.ofSeconds(30));
```

### 2. Batch Processing with Rate Limiting

```java
public void processBatch(List<Flix> flixes) {
    for (Flix flix : flixes) {
        try {
            if (!rateLimitingService.tryConsume("imdb.com")) {
                logger.warn("Rate limit hit, stopping batch");
                break; // Stop processing on rate limit
            }
            processFlixHere(flix);
        } catch (Exception e) {
            logger.error("Error processing flix", e);
        }
    }
}
```

### 3. Monitor Available Tokens

```java
long available = rateLimitingService.getAvailableTokens("imdb.com");
if (available < 2) {
    logger.warn("Low token count: {}, slowing down", available);
    Thread.sleep(1000);
}
```

### 4. Handle Rate Limit Exceptions Gracefully

```java
try {
    fetchData();
} catch (RateLimitExceededException e) {
    logger.warn("Rate limited, will retry later");
    // Queue for later processing or use retry service
}
```

## Testing

### Unit Tests

```bash
mvn test -Dtest=RateLimitingServiceTest
```

### Load Testing

```bash
# Test rate limiting under load
ab -n 100 -c 10 http://localhost:8080/api/v1/flixes/search?name=test
```

### Manual Testing

```bash
# Check rate limit status
curl http://localhost:8080/api/v1/rate-limits/status

# Trigger rate limit
for i in {1..20}; do
  curl http://localhost:8080/api/v1/flixes/123/enrich
done
```

## Troubleshooting

### Problem: Too Many Rate Limit Hits

**Solution**: Increase burst capacity or requests per minute

```yaml
cinesurfer:
  rate-limiting:
    imdb:
      requests-per-minute: 20  # Increase from 10
      burst-capacity: 10       # Increase from 5
```

### Problem: Operations Timing Out

**Solution**: Increase wait duration

```yaml
cinesurfer:
  rate-limiting:
    imdb:
      wait-duration-seconds: 60  # Increase from 30
```

### Problem: Still Getting Blocked by IMDb

**Solution**: Reduce rate further and add more delay

```yaml
cinesurfer:
  rate-limiting:
    imdb:
      requests-per-minute: 5   # Reduce
      burst-capacity: 2        # Reduce
  processing:
    retry-delay: 10000         # Increase delay
```

## Architecture Diagram

```
┌─────────────────┐
│   Controller    │
└────────┬────────┘
         │
         v
┌─────────────────┐
│  Retry Service  │◄────┐
└────────┬────────┘     │ Exponential
         │              │ Backoff
         v              │
┌─────────────────┐     │
│ Rate Limiter    │─────┘
└────────┬────────┘
         │
         v
┌─────────────────┐
│  Bucket (Host)  │
│  ┌──────────┐   │
│  │ Tokens: 5│   │
│  └──────────┘   │
└─────────────────┘
         │
         v
┌─────────────────┐
│  IMDb/YTS API   │
└─────────────────┘
```

## Migration Guide

### Updating Existing Code

**Before:**
```java
Document doc = Jsoup.connect(url).get();
```

**After:**
```java
if (!rateLimitingService.tryConsume("imdb.com")) {
    throw new RateLimitExceededException("Rate limit exceeded");
}
Document doc = Jsoup.connect(url).get();
```

**With Retry:**
```java
return retryService.executeWithImdbRetry(
    () -> Jsoup.connect(url).get(),
    "Fetch IMDb page"
);
```

## Performance Impact

- **Memory**: ~1KB per host (negligible)
- **CPU**: O(1) token consumption check
- **Latency**:
    - Without wait: <1ms overhead
    - With wait: Up to configured wait duration
- **Throughput**: Limited by configured rate limits

## Future Enhancements

- [ ] Distributed rate limiting with Redis
- [ ] Per-user rate limiting
- [ ] Dynamic rate limit adjustment based on response codes
- [ ] Circuit breaker integration
- [ ] Rate limit warming (gradual increase)