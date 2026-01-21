package reader;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.function.Consumer;

public class NEMParser {
	private static final DateTimeFormatter NEM_FILE_DATE = DateTimeFormatter.BASIC_ISO_DATE; // yyyyMMdd
	
	    public record Context(String nmi, int intervalMins) {
	        static Context empty() { return new Context(null, 30); }
	        boolean hasNmi() { return nmi != null && !nmi.isBlank(); }
	    }

	    // ====== Entry for each line ======
	    public static void processLine(String line,Context ctx,Consumer<Context> ctxUpdater, Consumer<String> sqlOut) {
	        String[] cols = CSV.split(line);

	        if (cols.length == 0) return;
	        String type = cols[0];

	        switch (type) {
	            case "100" -> {
	                // header - ignore for SQL generation
	            }
	            case "200" -> {
	                parse200(cols).ifPresent(ctxUpdater);
	            }
	            case "300" -> {
	                if (!ctx.hasNmi()) {
	                    // Edge case: 300 before 200
	                    // In production we would log; here we skip safely.
	                    return;
	                }
	                parse300(cols, ctx).forEach(sqlOut);
	            }
	            default -> {
	                // ignore unknown types (400/500 etc.)
	            }
	        }
	    }

	    // ====== Parse 200 record ======
	    private static Optional<Context> parse200(String[] cols) {
	        // Typical: 200,<NMI>,...,<intervalLength> somewhere in record.
	        // We will be defensive: require at least NMI.
	        if (cols.length < 2) return Optional.empty();

	        String nmi = cols[1].trim();
	        if (nmi.isEmpty()) return Optional.empty();

	        // Interval length can be missing or in different index; common is cols[8]
	        int interval = safeParseInt(get(cols, 8).orElse("30")).orElse(30);
	        if (interval <= 0) interval = 30;

	        return Optional.of(new Context(nmi, interval));
	    }

	    // ====== Parse 300 record => generate SQL rows (functional) ======
	    private static List<String> parse300(String[] cols, Context ctx) {
	        // 300,YYYYMMDD,val1,val2,...
	        if (cols.length < 3) return List.of();

	        Optional<LocalDate> dateOpt = parseNemDate(cols[1]);
	        if (dateOpt.isEmpty()) return List.of();

	        LocalDate date = dateOpt.get();

	        List<String> sqlLines = new ArrayList<>();
	        int intervalIndex = 0;

	        for (int i = 2; i < cols.length; i++) {
	            String raw = cols[i].trim();
	            intervalIndex++;

	            // 1) consumption null/blank -> skip insert
	            if (raw.isEmpty()) continue;

	            Optional<BigDecimal> consumptionOpt = safeParseDecimal(raw);

	            // 2) invalid/non-numeric consumption -> skip insert
	            if (consumptionOpt.isEmpty()) continue;

	            BigDecimal consumption = consumptionOpt.get();

	            // 3) timestamp calculation
	            LocalDateTime ts = toSqlTimestamp(date, intervalIndex, ctx.intervalMins());

	            // ✅ NEW: do not insert if timestamp or consumption is null
	            if (ts == null || consumption == null) continue;

	            sqlLines.add(QueryGenerator.insert(ctx.nmi(), ts, consumption));
	        }

	        return sqlLines;
	    }

	    // ====== Timestamp calculator ======
	    public static LocalDateTime toSqlTimestamp(LocalDate baseDate, int intervalIndex, int intervalMins) {
	        // intervalIndex starts at 1
	        int mins = Math.max(1, intervalMins);
	        long offset = (long) (intervalIndex - 1) * mins;
	        // Keep timezone simple: using local date-time representing UTC style timestamp.
	        return baseDate.atStartOfDay().plusMinutes(offset);
	    }

	    // ====== Utilities ======
	    private static Optional<String> get(String[] cols, int idx) {
	        return (idx >= 0 && idx < cols.length) ? Optional.ofNullable(cols[idx]) : Optional.empty();
	    }

	    private static Optional<Integer> safeParseInt(String s) {
	        try { return Optional.of(Integer.parseInt(s.trim())); }
	        catch (Exception e) { return Optional.empty(); }
	    }

	    private static Optional<BigDecimal> safeParseDecimal(String s) {
	        try { return Optional.of(new BigDecimal(s.trim())); }
	        catch (Exception e) { return Optional.empty(); }
	    }

	    private static Optional<LocalDate> parseNemDate(String s) {
	        try { return Optional.of(LocalDate.parse(s.trim(), NEM_FILE_DATE)); }
	        catch (DateTimeParseException e) { return Optional.empty(); }
	    }
	}