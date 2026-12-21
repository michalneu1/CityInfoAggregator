# CityInfoAggregator

Zestaw mikroserwisów, który dla nazwy miasta zwraca jeden agregat: dane bazowe, pogodę, ciekawostki i kursy lokalnej waluty.

## Architektura

![Diagram architektury](docs/architecture.png)

Źródło diagramu: [docs/architecture.puml](docs/architecture.puml)

| Serwis | Port | Odpowiedzialność |
|---|---|---|
| gateway-service | 8080 | jedyny publiczny endpoint, agregacja, circuit breaker, fallback |
| city-service | 8081 | geokodowanie i normalizacja nazwy miasta, cache 24h |
| weather-service | 8084 | pogoda bieżąca i prognoza 24h |
| info-service | 8083 | ciekawostki z okolicy i kursy lokalnej waluty |

Gateway najpierw pyta city-service o współrzędne, potem równolegle weather-service i info-service.

## Uruchomienie

Wymagany Docker.

```bash
docker compose up --build
```

Publicznie wystawiony jest tylko gateway (`http://localhost:8080`) oraz Kibana (`http://localhost:5601`).

Testy:

```bash
./mvnw test
```

## Zewnętrzne API

Żadne z użytych API nie wymaga klucza.

| API | Serwis | Do czego | Uwagi |
|---|---|---|---|
| [Nominatim](https://nominatim.org/release-docs/latest/api/Search/) | city-service | geokodowanie nazwy miasta | limit 1 req/s, wymagany nagłówek `User-Agent`, wyniki cache'owane 24h |
| [Open-Meteo](https://open-meteo.com/en/docs) | weather-service | pogoda bieżąca i prognoza godzinowa | |
| [Wikipedia GeoSearch](https://www.mediawiki.org/wiki/API:Geosearch) | info-service | artykuły w promieniu 10 km | język z parametru `lang` |
| [Frankfurter](https://frankfurter.dev) | info-service | kursy lokalnej waluty do PLN, EUR, USD | |

Każde wywołanie zewnętrzne ma retry z backoffem (3 próby) dla odpowiedzi 429 i 5xx.

## Przykładowe zapytania

### Pełny agregat

```bash
curl "http://localhost:8080/api/cities/Krakow?lang=pl&units=metric"
```

`200 OK`

```json
{
  "city": {"name": "Kraków", "country": "PL", "lat": 50.0619474, "lon": 19.9368564},
  "weather": {
    "temp": 18.4,
    "feelsLike": 17.9,
    "condition": "Cloudy",
    "forecastHours": [{"t": "2025-09-23T12:00:00Z", "temp": 19.2}]
  },
  "info": [
    {
      "title": "Rynek Główny w Krakowie",
      "snippet": "Główny plac Krakowa...",
      "url": "https://pl.wikipedia.org/wiki/Rynek_G%C5%82%C3%B3wny_w_Krakowie",
      "imageUrl": "https://upload.wikimedia.org/..."
    }
  ],
  "fx": {"localCurrency": "PLN", "rates": {"EUR": 0.23, "USD": 0.25}, "source": "Frankfurter"},
  "meta": {
    "requestedAt": "2025-09-23T11:48:00Z",
    "sources": ["Nominatim", "Open-Meteo", "Wikipedia", "Frankfurter"],
    "degraded": false
  }
}
```

### Odpowiedź częściowa

Gdy weather-service albo info-service nie odpowiada, gateway zwraca to, co ma.

```bash
docker compose stop weather-service
curl -i "http://localhost:8080/api/cities/Krakow"
```

`206 Partial Content` — brak pola `weather`, `meta.degraded = true`, a `meta.sources` nie zawiera `Open-Meteo`.

### Błędy

| Zapytanie | Status |
|---|---|
| `curl "http://localhost:8080/api/cities/Qwertyzzz"` | `404` miasto nie znalezione |
| `curl "http://localhost:8080/api/cities/Krakow?units=kelvin"` | `400` błąd walidacji |
| city-service niedostępny | `503` |

Błędy są zwracane w formacie `application/problem+json`.

### Parametry

| Parametr | Domyślnie | Dozwolone |
|---|---|---|
| `lang` | `pl` | kod języka, 2–3 małe litery |
| `units` | `metric` | `metric`, `imperial` |

## Niezawodność

- Circuit breaker (Resilience4j) w gatewayu, osobny dla każdego serwisu wewnętrznego: otwiera się przy 50% błędów z ostatnich 10 wywołań, po 10 s przepuszcza 2 wywołania próbne.
- Fallback: brak pogody lub informacji daje odpowiedź częściową `206`; brak city-service daje `503`.
- Limit czasu wywołania: 12 s.

## Obserwowalność

- Health: `/actuator/health`, liveness: `/actuator/health/liveness`, readiness: `/actuator/health/readiness` — na każdym serwisie. Compose używa readiness jako healthchecka.
- Tracing: Micrometer Tracing + OpenTelemetry. `traceId` i `spanId` są w każdej linii logu i są przekazywane między serwisami nagłówkiem `traceparent`.

### Logi w Kibanie

W compose (profil `elk`) każdy serwis wysyła logi JSON do Logstasha, a ten zapisuje je w Elasticsearchu.

1. Otwórz `http://localhost:5601`.
2. Wejdź w **Stack Management → Data Views → Create data view**.
3. W polu *Index pattern* wpisz `city-info-aggregator-*`, jako pole czasu wybierz `@timestamp` i zapisz.
4. Logi są w zakładce **Discover**.

Przydatne filtry: `traceId: "<id>"` pokazuje jedno żądanie we wszystkich serwisach, `app: "gateway-service"` zawęża do jednego serwisu.

## OpenAPI

Pliki: `gateway-service/openapi.yaml`, `city-service/openapi.yaml`, `weather-service/openapi.yaml`, `info-service/openapi.yaml`.

Na żywo: `/swagger-ui.html` oraz `/v3/api-docs` na porcie danego serwisu.
