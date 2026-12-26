# Project guide

## Architecture

```mermaid
flowchart LR
  INPUT[sample.csv] --> READER[NEMReaderNParser]
  READER --> CSV[CSV.split]
  CSV --> PARSER[NEMParser.processLine]
  PARSER -->|200 header updates NMI and interval context| CTX[Current file context]
  PARSER -->|300 interval record| DATE[Date and consumption parsing]
  DATE --> GEN[QueryGenerator]
  GEN --> SQL[insert.sql]
  PARSER -. unknown record types ignored .-> SKIP[No output]
```

The CLI reads the input line by line. Record type `200` updates the current NMI/interval context; type `300` records are converted into one SQL insert per valid non-empty numeric interval. Header/unsupported records produce no SQL. `NEMReaderNParser` currently chooses `sample.csv` and `insert.sql` in code rather than accepting command-line arguments.

## Technology decisions

- Java 17 is the practical baseline (the implementation uses records and modern switch labels); the code has no external runtime libraries or build-tool configuration.
- `BigDecimal` is used for consumption values to avoid binary floating-point formatting, and `java.time` handles NEM dates and interval timestamps.
- Parsing, line/file orchestration, CSV splitting, and SQL rendering are separated into `NEMParser`, `NEMReaderNParser`, `CSV`, and `QueryGenerator`.
- SQL is emitted as a text file for a downstream database import; this project does not connect to a database.

## Setup

Requirements: JDK 17 or newer. From the repository root:

```sh
git clone https://github.com/prachi8619/NEMFileParser.git
cd NEMFileParser
mkdir -p out
javac --release 17 -d out CSV.java QueryGenerator.java NEMParser.java NEMReaderNParser.java
java -cp out reader.NEMReaderNParser
```

The run reads `sample.csv` and writes/replaces `insert.sql` in the current working directory. Change the input/output paths in `NEMReaderNParser.java` to process other files; argument-based paths are not implemented yet.

## Automated test coverage

No automated tests, build configuration, or CI workflow are currently present. There is no test report or coverage metric. `sample.csv` and `insert.sql` provide sample input/output for a manual smoke check. Useful first tests would cover quoted/escaped CSV fields, malformed dates and numbers, missing context before a `300` record, interval timestamp boundaries, SQL escaping, and multiple meter headers.

## Deployment

This is a batch CLI utility, not a hosted service. Compile it for the target Java runtime and run it in a controlled environment with read/write access to the input and output paths. Review the generated SQL before importing; the target database must have a compatible `meter_readings(nmi, timestamp, consumption)` table. There is no packaged JAR, container, database migration, or automated deployment workflow.

## Known limitations and future enhancements

- `CSV.split()` splits on commas and does not implement quoted CSV fields or escaped quotes.
- Only record types `200` and `300` are used. Invalid dates/values and `300` records received before an NMI context are skipped; skipped records are not reported.
- Input/output filenames are hard-coded, output is overwritten, and the parser processes a narrow NEM record subset.
- Timestamps are generated as local date-times from midnight without explicit timezone metadata.
- SQL is assembled as text. Although NMI apostrophes are doubled, review the output and target schema before execution.
- Add a real CSV parser, command-line arguments, structured diagnostics, JUnit tests, and a documented NEM field/schema contract before using this as a production import pipeline.
