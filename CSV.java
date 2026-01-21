package reader;

final class CSV {
    static String[] split(String line) {
        return line.split(",", -1);
    }
}
