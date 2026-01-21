package reader;
import java.io.*;
import java.util.concurrent.atomic.AtomicReference;

public class NEMReaderNParser {

	public static void main(String[] args) {
	        //TODO : Get File from Arguments + Check File Presence + Check Format

	        String inputFile = "sample.csv";
	        String outputFile = "insert.sql";

	        AtomicReference<NEMParser.Context> context =
	                new AtomicReference<>(NEMParser.Context.empty());

	        // Use try-with-resources for correct IO handling.
	        try (BufferedReader br = new BufferedReader(new FileReader(inputFile));
	             BufferedWriter bw = (outputFile != null)
	                     ? new BufferedWriter(new FileWriter(outputFile))
	                     : new BufferedWriter(new OutputStreamWriter(System.out))) {

	            String line;
	            while ((line = br.readLine()) != null) {
	                line = line.trim();
	                if (line.isEmpty()) continue;

	                NEMParser.processLine(
	                        line,
	                        context.get(),
	                        context::set,
	                        sql -> writeLine(bw, sql)
	                );
	            }
	            bw.flush();

	        } catch (IOException e) {
	            System.err.println("I/O error: " + e.getMessage());
	            e.printStackTrace(System.err);
	            System.exit(2);
	        } catch (RuntimeException e) {
	            // If parsing throws runtime exceptions, fail gracefully
	            e.printStackTrace(System.err);
	            System.exit(3);
	        }
	    }

	    private static void writeLine(BufferedWriter bw, String sql) {
	        try {
	            bw.write(sql);
	            bw.newLine();
	        } catch (IOException e) {
	            throw new UncheckedIOException(e);
	        }
	    }
}