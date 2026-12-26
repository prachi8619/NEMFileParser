# NEM File Parser

A small Java command-line tool that reads NEM-style CSV records and writes SQL `INSERT` statements for meter readings.

See the [project guide](docs/PROJECT_GUIDE.md) for the architecture, Java setup, test status, deployment guidance, and known format limitations.

## Quick start

With JDK 17 installed, compile and run from the repository root:

```sh
mkdir -p out
javac --release 17 -d out CSV.java QueryGenerator.java NEMParser.java NEMReaderNParser.java
java -cp out reader.NEMReaderNParser
```

The current CLI reads `sample.csv` and overwrites `insert.sql` in the working directory.
