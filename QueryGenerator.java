package reader;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

final class QueryGenerator {
	private static final DateTimeFormatter SQL_TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    static String insert(String nmi, LocalDateTime ts, BigDecimal consumption) {
        String safeNmi = (nmi == null) ? "" : nmi.replace("'", "''");
        String tsStr = ts.format(SQL_TIMESTAMP);
        return "INSERT INTO meter_readings (nmi, timestamp, consumption) VALUES ('"
                + safeNmi + "', '" + tsStr + "', " + consumption.toPlainString() + ");";
    }
}