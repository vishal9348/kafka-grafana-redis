# Kafka + MySQL Dev Environment — Operations Cheatsheet

Commands for inspecting topics, partitions, message counts, and consumer
progress for the stack defined in `docker-compose.yml` (Kafka KRaft mode +
MySQL 8). All commands are run from the project root on **Windows
PowerShell**. Bash equivalents are noted where line continuation differs.

Container names assumed:
- `kafka-broker`
- `mysql-db`

If your container names differ, adjust accordingly (`docker ps` to check).

---

## 1. Container basics

```powershell
# List running containers
docker ps

# Start / stop the stack
docker compose up -d
docker compose down

# Tail logs
docker logs -f kafka-broker
docker logs -f mysql-db
```

---

## 2. Topic management

```powershell
# List all topics
docker exec -it kafka-broker /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list

# Describe a single topic (partitions, replicas, leaders, ISR)
docker exec -it kafka-broker /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --describe --topic my-kafka-topic

# Create a topic manually (partitions=3, replication-factor=1 for single-node)
docker exec -it kafka-broker /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --create --topic my-kafka-topic --partitions 3 --replication-factor 1

# Delete a topic
docker exec -it kafka-broker /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --delete --topic my-kafka-topic

# Increase partitions (cannot decrease)
docker exec -it kafka-broker /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --alter --topic my-kafka-topic --partitions 6
```

> Deleting and recreating a topic is the fastest way to clear a bad
> message that a consumer keeps retrying.

---

## 3. Message counts (published vs. present)

Use `kafka-get-offsets.sh` — `kafka.tools.GetOffsetShell` is **not available**
in the official `apache/kafka` image.

```powershell
# Latest offset per partition (= total messages written, if no retention/compaction)
docker exec -it kafka-broker /opt/kafka/bin/kafka-get-offsets.sh --bootstrap-server localhost:9092 --topic my-kafka-topic --time -1

# Earliest offset per partition
docker exec -it kafka-broker /opt/kafka/bin/kafka-get-offsets.sh --bootstrap-server localhost:9092 --topic my-kafka-topic --time -2
```

Output looks like:

```
my-kafka-topic:0:5
my-kafka-topic:1:5
my-kafka-topic:2:5
```

Each line is `topic:partition:offset`. With `--time -1` the offset is the
**next** offset (i.e. messages written to that partition). With `--time -2`
it's the earliest retained offset.

**Total published (PowerShell):**

```powershell
docker exec -it kafka-broker /opt/kafka/bin/kafka-get-offsets.sh --bootstrap-server localhost:9092 --topic my-kafka-topic --time -1 |
  ForEach-Object { ($_ -split ':')[2] } |
  Measure-Object -Sum |
  Select-Object -ExpandProperty Sum
```

**Messages currently retained** = sum(latest) − sum(earliest). Only matters
if retention/compaction has removed old segments; for a fresh dev topic the
two are the same.

---

## 4. Produce messages from the CLI

```powershell
# Interactive producer — type lines, Ctrl+C to exit
docker exec -it kafka-broker /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic my-kafka-topic

# Produce with a key (format: key:value)
docker exec -it kafka-broker /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic my-kafka-topic --property "parse.key=true" --property "key.separator=:"
```

---

## 5. Consume messages from the CLI

```powershell
# Read from the beginning and keep tailing
docker exec -it kafka-broker /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic my-kafka-topic --from-beginning

# Show key + value + partition + offset
docker exec -it kafka-broker /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic my-kafka-topic --from-beginning --property print.key=true --property print.partition=true --property print.offset=true

# Read only new messages (no --from-beginning), limit to N then exit
docker exec -it kafka-broker /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic my-kafka-topic --max-messages 10
```

> The console consumer uses its own consumer group and does **not** affect
> your Spring app's offsets.

---

## 6. Consumer group progress and lag

This is the authoritative way to check whether your Spring consumer is
keeping up.

```powershell
# List all consumer groups
docker exec -it kafka-broker /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --list

# Describe a group: CURRENT-OFFSET, LOG-END-OFFSET, LAG per partition
docker exec -it kafka-broker /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --group all-dev-tools-group
```

Interpretation:
- **CURRENT-OFFSET** — last offset committed by your app.
- **LOG-END-OFFSET** — last offset written to the partition.
- **LAG** — `LOG-END-OFFSET − CURRENT-OFFSET`. `0` means fully caught up.

**Reset a group's offsets** (useful after clearing bad messages):

```powershell
# Dry run first — shows what would change
docker exec -it kafka-broker /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --group all-dev-tools-group --topic my-kafka-topic --reset-offsets --to-earliest --dry-run

# Apply
docker exec -it kafka-broker /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --group all-dev-tools-group --topic my-kafka-topic --reset-offsets --to-earliest --execute
```

> The group must have **no active members** for the reset to work — stop the
> Spring app first.

**Delete a group** (e.g. to start fresh with `auto-offset-reset=earliest`):

```powershell
docker exec -it kafka-broker /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --delete --group all-dev-tools-group
```

---

## 7. Partition-level inspection

```powershell
# Per-partition offsets (already covered in §3)
docker exec -it kafka-broker /opt/kafka/bin/kafka-get-offsets.sh --bootstrap-server localhost:9092 --topic my-kafka-topic --time -1

# Check which broker leads which partition and the in-sync replicas
docker exec -it kafka-broker /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --describe --topic my-kafka-topic
```

In the `--describe` output, look at `Partition`, `Leader`, `Replicas`, and
`Isr`. With a single broker, `Leader` and `Replicas` will all be `1`.

---

## 8. End-to-end verification flow

1. **Publish** a product:
   ```powershell
   curl.exe -X POST http://localhost:8080/api/products -H "Content-Type: application/json" -d "{\"name\":\"Widget\",\"price\":19.99}"
   ```
   (In PowerShell, escape the inner quotes with `\"` — native `curl` on
   Windows mangles unescaped JSON. Or use `Invoke-RestMethod`.)

2. **Count published**:
   ```powershell
   docker exec -it kafka-broker /opt/kafka/bin/kafka-get-offsets.sh --bootstrap-server localhost:9092 --topic my-kafka-topic --time -1
   ```

3. **Check consumption lag**:
   ```powershell
   docker exec -it kafka-broker /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --group all-dev-tools-group
   ```
   `LAG` should be `0` after a moment.

4. **Confirm the business write** (audit row persisted):
   ```powershell
   docker exec -it mysql-db mysql -u appuser -papppassword myapp_db -e "SELECT * FROM product_audit ORDER BY id DESC LIMIT 5;"
   ```

5. **Confirm the app log** shows:
   ```
   Published ProductCreatedEvent id=... to my-kafka-topic-...
   Received ProductCreatedEvent: ...
   ```

---

## 9. MySQL quick checks

```powershell
# Open a shell
docker exec -it mysql-db mysql -u appuser -papppassword myapp_db

# One-off query
docker exec -it mysql-db mysql -u appuser -papppassword myapp_db -e "SELECT COUNT(*) FROM products;"

# Confirm the DB exists and the user can connect from any host
docker exec -it mysql-db mysql -u root -prootpassword -e "SELECT user, host FROM mysql.user WHERE user='appuser';"
```

---

## 10. Bash equivalents (Git Bash / WSL)

The same commands work; only line continuation differs (`\` instead of the
PowerShell backtick) and `awk` is available for summing:

```bash
docker exec -it kafka-broker /opt/kafka/bin/kafka-get-offsets.sh \
  --bootstrap-server localhost:9092 \
  --topic my-kafka-topic \
  --time -1 \
  | awk -F ":" '{sum += $3} END {print "Total messages published: " sum}'
```

---

## 11. Common failure modes and quick fixes

| Symptom | Likely cause | Fix |
|---|---|---|
| `ClassNotFoundException: ...ProductCreatedEvent` at startup | FQN in `JsonDeserializer.VALUE_DEFAULT_TYPE` doesn't match the real package | Fix the string, `mvn clean compile`, restart |
| `No type information in headers and no default type provided` | `JsonDeserializer` used without `VALUE_DEFAULT_TYPE` | Set it, or keep `USE_TYPE_INFO_HEADERS=true` with matching packages |
| `This error handler cannot process 'SerializationException's directly` | Value deserializer not wrapped | Use `ErrorHandlingDeserializer` + delegate `JsonDeserializer` |
| Consumer stuck retrying offset 0 | Bad message from a prior run | Delete topic, or reset the group to `--to-latest` |
| `Could not find or load main class kafka.tools.GetOffsetShell` | Class removed from modern images | Use `kafka-get-offsets.sh` |
| `Missing expression after unary operator '--'` in PowerShell | Used `\` line continuation | Put command on one line, or use backtick |
| `Communications link failure` (MySQL) | Container not ready / wrong host | Wait for `ready for connections`; try `127.0.0.1` instead of `localhost` |