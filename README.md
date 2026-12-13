# Plagiarism & Text Similarity Checker

Java console tool that compares two text documents, measures how similar they are
(Jaccard similarity for unique words and for 3-grams), finds copied phrases and writes a report.

- Presentation: <https://docs.google.com/presentation/d/1WeZhBYr7TUlxTXT5BtGunszFv2H7_S49SMP8fiJ2L8A/edit?slide=id.p1#slide=id.p1>
- Video demo: <https://drive.google.com/file/d/1fYt_fGjQuyN3GZDDVpGiwyA7vmd3FBHI/view?usp=sharing>
- Video demo: <https://youtu.be/mnBUAYJnMSE>

## 1. Overview

**Pipeline:**

1. Read two documents from files (`Scanner`)
2. Clean text: lowercase, remove punctuation, normalize spaces and new lines
3. Split into word tokens (optional stop-word filter)
4. Generate 3-grams (sliding window of 3 words)
5. Calculate Jaccard similarity for unique words and for 3-grams
6. Find matching 3-grams and shared keywords
7. Print the report, save it to `report_output.txt`, show the risk verdict

### Design
Every step is a small function (22 functions). `analyze()` connects them and builds the report.
`main()` shows a menu: compare two files, type two texts, run all tests.

### Settings
- `N = 3` - size of the n-gram
- `useStopWords = false` - set to `true` to remove words from `STOP_WORDS` before comparing

### Challenges
- Empty documents and documents shorter than N: no n-grams, so every Jaccard returns 0 instead of dividing by zero.
- Different formatting (capital letters, punctuation, extra spaces and new lines) -> `cleanText()`.
- Apostrophes: "don't" and "dont" must be the same word.

### Possible improvements
- Cosine similarity or Levenshtein distance for sentences with a few changed words
- Compare more than two documents
- Highlight matching phrases in the original text

## 2. Algorithms and data structures

| Structure | Where used | Why |
|-----------|-----------|-----|
| `List<String>` | words and n-grams | keeps order, sliding window |
| `LinkedHashSet<String>` | unique words / n-gram sets | no duplicates, keeps order for the matched phrases |
| `LinkedHashMap<String,Integer>` | word frequencies | word -> count, for shared keywords |

**Jaccard:** `J(A, B) = |A ∩ B| / |A ∪ B| * 100%`

**N-grams:** for words `[a, b, c, d]` and N = 3 -> `"a b c"`, `"b c d"`

**Risk verdict (based on 3-gram similarity):** below 20% LOW, 20%-50% MODERATE, above 50% HIGH.
If both documents are shorter than N words, the verdict uses the unique word similarity.

## 3. How to run

```
java src/PlagiarismChecker.java doc_a.txt doc_b.txt   # compare two files, saves report_output.txt
java src/PlagiarismChecker.java                       # menu (files, typed text, all tests)
```
In IntelliJ IDEA: set Working directory to the project root.

## 4. Tests

12 test cases. Input: `tests/input/testNN_a.txt` and `tests/input/testNN_b.txt`.
Expected output: `tests/expected/testNN.txt`. Real output is written to `tests/actual/` and compared.

| Test | Case |
|------|------|
| 01 | example from the assignment (MODERATE) |
| 02 | identical documents, 2 lines (HIGH) |
| 03 | completely different documents (LOW) |
| 04 | both documents empty (edge) |
| 05 | one document empty (edge) |
| 06 | single-word documents, shorter than N (edge) |
| 07 | one document shorter than N, other is long (edge) |
| 08 | same text, different case and punctuation |
| 09 | same text, extra spaces and new lines |
| 10 | a few words changed (exactly 50% -> MODERATE) |
| 11 | apostrophes: "Don't" vs "Dont" |
| 12 | same sentences in different order |

## 5. Screenshots

<<img width="449" height="431" alt="image" src="https://github.com/user-attachments/assets/ae4ea8d7-04dd-46a9-b29e-b19de3af2779" />
 "Passed 12 of 12">
<<img width="766" height="737" alt="image" src="https://github.com/user-attachments/assets/07198389-0ebd-42ef-870e-a6f043133d14" />
>
<<img width="510" height="496" alt="image" src="https://github.com/user-attachments/assets/68f22559-949f-4973-ac6c-67df966761c8" />
 >
>
