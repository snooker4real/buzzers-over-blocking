# Buzzers Over Blocking (Quarkus + Mutiny POC)

POC qui illustre la différence entre:
- style bloquant (thread immobilisé),
- style réactif avec Mutiny (`Uni` / `Multi`) et traitement non bloquant.

Le projet inclut aussi des benchmarks pour comparer les deux approches.

## Démarrage

Lancer en mode dev:

```bash
mvn quarkus:dev
```

API locale: `http://localhost:8080`  
Swagger UI: `http://localhost:8080/q/swagger-ui`

## Endpoints principaux

### Scénarios "restaurant"

Blocking (thread bloqué):

```bash
curl "http://localhost:8080/restaurant/blocking/meal/burger?delayMs=350"
```

Reactive (buzzer + callback):

```bash
curl "http://localhost:8080/restaurant/reactive/meal/burger?delayMs=350"
```

Reactive avec fallback en cas d'échec:

```bash
curl "http://localhost:8080/restaurant/reactive/disaster/pasta?delayMs=250"
```

Flux continu (`Multi`) d'appetizers:

```bash
curl -N "http://localhost:8080/restaurant/reactive/appetizers?delayMs=150"
```

### Endpoints benchmark

Chaîne "db -> orders -> receipt" bloquante:

```bash
curl "http://localhost:8080/bench/blocking/receipt/42?dbMs=100&orderMs=200&receiptMs=50"
```

Même chaîne en Mutiny:

```bash
curl "http://localhost:8080/bench/reactive/receipt/42?dbMs=100&orderMs=200&receiptMs=50"
```

Fan-out séquentiel bloquant vs fan-out réactif parallèle:

```bash
curl "http://localhost:8080/bench/blocking/fanout?orders=20&perOrderMs=20"
curl "http://localhost:8080/bench/reactive/fanout?orders=20&perOrderMs=20"
```

## Benchmark HTTP sous charge

Script prêt à l'emploi:

```bash
chmod +x ./scripts/benchmark.sh
./scripts/benchmark.sh
```

Variables utiles:

```bash
REQUESTS=400 CONCURRENCY=32 DB_MS=40 ORDER_MS=80 RECEIPT_MS=20 ./scripts/benchmark.sh
```

Le script compare:
- latence moyenne,
- p95,
- max,
- débit estimé.

## Benchmark local (sans HTTP)

Runner Java simple pour comparer les flows côté JVM:

```bash
mvn -DskipTests exec:java -Dexec.mainClass=com.example.restaurant.BenchmarkRunner
```

Paramètres optionnels:

```bash
mvn -DskipTests exec:java \
  -Dexec.mainClass=com.example.restaurant.BenchmarkRunner \
  -Dbench.iterations=100 \
  -Dbench.dbMs=20 \
  -Dbench.orderMs=40 \
  -Dbench.receiptMs=10 \
  -Dbench.fanoutOrders=20 \
  -Dbench.fanoutDelayMs=8
```

## Tests

```bash
mvn test
```
