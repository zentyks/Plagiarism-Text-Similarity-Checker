import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;

/**
 * Plagiarism & Text Similarity Checker.
 * Compares two documents using Jaccard similarity (unique words and 3-grams),
 * finds matching phrases and writes a structured report.
 */
public class PlagiarismChecker {

    // ---------- Settings (you can change them) ----------

    static final int N = 3;                 // size of n-gram (3 words in a row)
    static boolean useStopWords = false;    // true = remove stop words before comparing
    static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
            "the", "is", "at", "which", "a", "an", "of", "on", "and", "or", "to"));

    // ---------- 1. Files ----------

    // Reads the whole file (many lines) and returns it as one string
    public static String readFile(String path) {
        StringBuilder text = new StringBuilder();
        try (Scanner reader = new Scanner(new File(path), "UTF-8")) {
            while (reader.hasNextLine()) {
                text.append(reader.nextLine()).append("\n");
            }
        } catch (FileNotFoundException e) {
            System.out.println("File not found: " + path);
        }
        return text.toString();
    }

    // Writes text to a file (creates the folder if needed)
    public static void writeFile(String path, String content) {
        File parent = new File(path).getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        try (PrintWriter writer = new PrintWriter(path, "UTF-8")) {
            writer.print(content);
        } catch (Exception e) {
            System.out.println("Cannot write file: " + path);
        }
    }

    // ---------- 2. Cleaning and tokenization ----------

    // lowercase, remove punctuation, normalize spaces and new lines
    public static String cleanText(String text) {
        String result = text.toLowerCase();
        result = result.replaceAll("['\u2019]", "");              // don't -> dont
        result = result.replaceAll("[^\\p{L}\\p{N}\\s]", " ");     // punctuation -> space
        result = result.replaceAll("\\s+", " ");                   // many spaces/new lines -> one space
        return result.trim();
    }

    // Splits clean text into words
    public static List<String> tokenize(String cleaned) {
        if (cleaned.isEmpty()) {
            return new ArrayList<>();   // empty document = no words
        }
        return new ArrayList<>(Arrays.asList(cleaned.split(" ")));
    }

    // Removes stop words from the list of words
    public static List<String> removeStopWords(List<String> words) {
        List<String> result = new ArrayList<>();
        for (String w : words) {
            if (!STOP_WORDS.contains(w)) {
                result.add(w);
            }
        }
        return result;
    }

    // Text -> list of words (all steps together)
    public static List<String> prepareText(String text) {
        List<String> words = tokenize(cleanText(text));
        if (useStopWords) {
            words = removeStopWords(words);
        }
        return words;
    }

    // ---------- 3. N-grams ----------

    // Sliding window: [a, b, c, d] with n = 3 -> "a b c", "b c d"
    public static List<String> generateNGrams(List<String> words, int n) {
        List<String> ngrams = new ArrayList<>();
        for (int i = 0; i + n <= words.size(); i++) {
            ngrams.add(String.join(" ", words.subList(i, i + n)));
        }
        return ngrams;   // if there are fewer than n words, the loop does not run -> empty list
    }

    // ---------- 4. Similarity ----------

    // Elements that exist in both sets (keeps the order of set a)
    public static Set<String> findCommon(Set<String> a, Set<String> b) {
        Set<String> common = new LinkedHashSet<>(a);
        common.retainAll(b);
        return common;
    }

    // Number of elements in A or B
    public static int unionSize(Set<String> a, Set<String> b) {
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return union.size();
    }

    // J(A, B) = |A intersect B| / |A union B| * 100
    public static double calculateJaccard(int common, int union) {
        if (union == 0) {
            return 0;   // nothing to compare -> no division by zero
        }
        return (double) common / union * 100;
    }

    // LOW < 20, MODERATE 20-50, HIGH > 50
    public static String getVerdict(double percent) {
        if (percent < 20) {
            return "LOW SIMILARITY";
        } else if (percent <= 50) {
            return "MODERATE SIMILARITY";
        } else {
            return "HIGH SIMILARITY";
        }
    }

    // ---------- 5. Keywords ----------

    // How many times each word appears (keeps the order of first appearance)
    public static Map<String, Integer> countFrequency(List<String> words) {
        Map<String, Integer> freq = new LinkedHashMap<>();
        for (String w : words) {
            freq.put(w, freq.getOrDefault(w, 0) + 1);
        }
        return freq;
    }

    // Shared words with the highest total frequency (A + B)
    public static List<String> topSharedKeywords(Map<String, Integer> freqA,
                                                 Map<String, Integer> freqB, int limit) {
        List<String> shared = new ArrayList<>();
        for (String w : freqA.keySet()) {
            if (freqB.containsKey(w)) {
                shared.add(w);
            }
        }
        List<String> top = new ArrayList<>();
        while (top.size() < limit && !shared.isEmpty()) {
            String best = shared.get(0);
            for (String w : shared) {
                if (freqA.get(w) + freqB.get(w) > freqA.get(best) + freqB.get(best)) {
                    best = w;
                }
            }
            top.add(best);
            shared.remove(best);
        }
        return top;
    }

    // ---------- 6. Report ----------

    // One line of the metrics block
    public static String metricLine(String label, double percent, int common, int union, String unit) {
        return String.format(Locale.US, "%-36s%.2f%% (%d / %d %s)\n",
                label, percent, common, union, unit);
    }

    // Section with matching phrases
    public static String matchedSection(Set<String> commonGrams) {
        StringBuilder sb = new StringBuilder();
        sb.append("\n--- MATCHED PHRASES (").append(N).append("-GRAMS) ---\n");
        if (commonGrams.isEmpty()) {
            sb.append("No matching phrases found.\n");
        }
        int number = 1;
        for (String phrase : commonGrams) {
            sb.append(number).append(". \"").append(phrase).append("\"\n");
            number++;
        }
        return sb.toString();
    }

    // Section with shared keywords
    public static String keywordsSection(Map<String, Integer> freqA, Map<String, Integer> freqB) {
        StringBuilder sb = new StringBuilder();
        sb.append("\n--- SHARED KEYWORDS (TOP FREQUENCY) ---\n");
        List<String> top = topSharedKeywords(freqA, freqB, 5);
        if (top.isEmpty()) {
            sb.append("No shared keywords.\n");
        }
        for (String w : top) {
            sb.append("- ").append(w)
              .append(" (A: ").append(freqA.get(w))
              .append(", B: ").append(freqB.get(w)).append(")\n");
        }
        return sb.toString();
    }

    // Main logic: two documents -> full report
    public static String analyze(String nameA, String textA, String nameB, String textB) {
        List<String> wordsA = prepareText(textA);
        List<String> wordsB = prepareText(textB);

        Set<String> uniqueA = new LinkedHashSet<>(wordsA);
        Set<String> uniqueB = new LinkedHashSet<>(wordsB);
        Set<String> gramsA = new LinkedHashSet<>(generateNGrams(wordsA, N));
        Set<String> gramsB = new LinkedHashSet<>(generateNGrams(wordsB, N));

        Set<String> commonWords = findCommon(uniqueA, uniqueB);
        Set<String> commonGrams = findCommon(gramsA, gramsB);
        int wordUnion = unionSize(uniqueA, uniqueB);
        int gramUnion = unionSize(gramsA, gramsB);

        double wordSim = calculateJaccard(commonWords.size(), wordUnion);
        double gramSim = calculateJaccard(commonGrams.size(), gramUnion);

        // If both documents are too short for n-grams, we use word similarity for the verdict
        boolean tooShort = gramsA.isEmpty() && gramsB.isEmpty();
        String verdict = getVerdict(tooShort ? wordSim : gramSim);

        StringBuilder report = new StringBuilder();
        report.append("=== PLAGIARISM & SIMILARITY REPORT ===\n");
        report.append("Document A: ").append(nameA).append(" (").append(wordsA.size()).append(" words)\n");
        report.append("Document B: ").append(nameB).append(" (").append(wordsB.size()).append(" words)\n");
        report.append("\n--- SIMILARITY METRICS ---\n");
        report.append(metricLine("Unique Word Similarity (Jaccard):", wordSim,
                commonWords.size(), wordUnion, "unique words"));
        report.append(metricLine(N + "-Gram Phrase Similarity (Jaccard):", gramSim,
                commonGrams.size(), gramUnion, "phrases"));
        report.append(String.format("%-36s%s\n", "Overall Risk Verdict:", verdict));
        if (tooShort) {
            report.append("Note: both documents are shorter than ").append(N)
                  .append(" words, so the verdict uses word similarity.\n");
        }
        report.append(matchedSection(commonGrams));
        report.append(keywordsSection(countFrequency(wordsA), countFrequency(wordsB)));
        return report.toString();
    }

    // ---------- 7. Compare files / console ----------

    // Reads two files, prints the report and saves it to report_output.txt
    public static void compareFiles(String pathA, String pathB) {
        String report = analyze(new File(pathA).getName(), readFile(pathA),
                                new File(pathB).getName(), readFile(pathB));
        System.out.print(report);
        writeFile("report_output.txt", report);
        System.out.println("\nReport saved to report_output.txt");
    }

    // Asks the user to type two texts
    public static String[] readFromConsole(Scanner input) {
        String[] texts = new String[2];
        System.out.print("Enter text A: ");
        texts[0] = input.nextLine();
        System.out.print("Enter text B: ");
        texts[1] = input.nextLine();
        return texts;
    }

    public static void printMenu() {
        System.out.println();
        System.out.println("=== Plagiarism & Text Similarity Checker ===");
        System.out.println("1. Compare two files");
        System.out.println("2. Type two texts");
        System.out.println("3. Run all tests");
        System.out.println("0. Exit");
        System.out.print("Your choice: ");
    }

    // ---------- 8. Tests ----------

    // One test: reads testNN_a.txt and testNN_b.txt, compares result with expected file
    public static boolean runTest(String name) {
        String nameA = name + "_a.txt";
        String nameB = name + "_b.txt";
        String report = analyze(nameA, readFile("tests/input/" + nameA),
                                nameB, readFile("tests/input/" + nameB));
        writeFile("tests/actual/" + name + ".txt", report);
        String expected = readFile("tests/expected/" + name + ".txt");
        return report.equals(expected);
    }

    public static void runAllTests(int count) {
        int passed = 0;
        for (int i = 1; i <= count; i++) {
            String name = String.format("test%02d", i);
            boolean ok = runTest(name);
            System.out.println(name + ": " + (ok ? "PASS" : "FAIL"));
            if (ok) {
                passed++;
            }
        }
        System.out.println("Passed " + passed + " of " + count);
    }

    // ---------- 9. main ----------

    public static void main(String[] args) {
        if (args.length == 2) {
            // java PlagiarismChecker doc_a.txt doc_b.txt
            compareFiles(args[0], args[1]);
            return;
        }

        Scanner input = new Scanner(System.in, "UTF-8");
        boolean running = true;
        while (running) {
            printMenu();
            if (!input.hasNextLine()) {
                break;
            }
            String choice = input.nextLine().trim();
            if (choice.equals("1")) {
                System.out.print("Path to document A: ");
                String pathA = input.nextLine().trim();
                System.out.print("Path to document B: ");
                String pathB = input.nextLine().trim();
                compareFiles(pathA, pathB);
            } else if (choice.equals("2")) {
                String[] texts = readFromConsole(input);
                System.out.print(analyze("typed text A", texts[0], "typed text B", texts[1]));
            } else if (choice.equals("3")) {
                runAllTests(12);
            } else if (choice.equals("0")) {
                running = false;
            } else {
                System.out.println("Wrong choice, try again.");
            }
        }
        input.close();
    }
}
