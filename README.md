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

Wymagany Docker. Klucze API nie są potrzebne.

```bash
docker compose up --build
```

Na zewnątrz dostępne są tylko gateway (`http://localhost:8080`) i Kibana (`http://localhost:5601`). Porty pozostałych serwisów są widoczne tylko wewnątrz sieci Dockera.

### Testy

Wymagane JDK 25.

```bash
./mvnw test                    # wszystkie serwisy
./mvnw test -pl city-service   # jeden serwis
```

W PowerShellu zamiast `./mvnw` użyj `.\mvnw.cmd`.

## Zewnętrzne API

Żadne z użytych API nie wymaga klucza.

| API | Serwis | Do czego | Uwagi |
|---|---|---|---|
| [Nominatim](https://nominatim.org/release-docs/latest/api/Search/) | city-service | geokodowanie nazwy miasta | limit 1 req/s, wymagany nagłówek `User-Agent`, wyniki cache'owane 24h |
| [Photon](https://photon.komoot.io) | city-service | wyszukiwanie rozmyte, gdy Nominatim nic nie znajdzie | wynik przyjmowany tylko przy podobieństwie nazwy ≥ 0,93 (Jaro-Winkler po transliteracji) |
| [Open-Meteo](https://open-meteo.com/en/docs) | weather-service | pogoda bieżąca i prognoza godzinowa | |
| [Wikipedia GeoSearch](https://www.mediawiki.org/wiki/API:Geosearch) | info-service | do 3 najbliższych artykułów w promieniu 10 km | język z parametru `lang` |
| [Frankfurter](https://frankfurter.dev) | info-service | kursy lokalnej waluty do PLN, EUR, USD | gdy waluta nie jest obsługiwana, odpowiedź nie ma pola `fx` |

Każde wywołanie zewnętrzne ma retry z backoffem (łącznie do 3 prób) dla odpowiedzi 429 i 5xx, timeoutów i błędów połączenia.

## Przykładowe zapytania

### Pełny agregat

```bash
curl "http://localhost:8080/api/cities/Krakow?lang=pl&units=metric"
```

`200 OK` (wartości przykładowe, listy skrócone)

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
docker compose start weather-service
```

`206 Partial Content` — brak pola `weather`, `meta.degraded = true`, a `meta.sources` nie zawiera `Open-Meteo`.

Brak samych kursów (`fx`) nie oznacza degradacji: status pozostaje `200`.

### Literówki i transliteracja

```bash
curl "http://localhost:8080/api/cities/Krakkow"
```

`200 OK` — `city.name = "Kraków"`, a `meta.sources` zawiera `Photon` zamiast `Nominatim`.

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
| `lang` | `pl` | kod języka, 2–3 małe litery; wybiera wersję językową Wikipedii |
| `units` | `metric` | `metric`, `imperial`; dotyczy pogody |

## Niezawodność

- Circuit breaker (Resilience4j) w gatewayu, osobny dla każdego serwisu wewnętrznego: otwiera się przy co najmniej 50% błędów z ostatnich 10 wywołań (ocena od 5 wywołań), po 10 s przepuszcza 2 wywołania próbne. Odpowiedzi 404 i 400 nie są liczone.
- Fallback: brak pogody lub informacji daje odpowiedź częściową `206`; brak city-service daje `503`.
- Limity czasu: 12 s na całe wywołanie w circuit breakerze; gateway → serwisy: 2 s na połączenie i 10 s na odpowiedź; serwisy → zewnętrzne API: 2 s i 5 s.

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

Na żywo w gatewayu: `http://localhost:8080/swagger-ui.html` oraz `http://localhost:8080/v3/api-docs`. Pozostałe serwisy mają te same ścieżki na swoich portach, ale w compose nie są one wystawione na zewnątrz.
