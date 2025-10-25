import java.io.File;
import java.io.IOException;
import java.util.*;

// Observable/Observer is deprecated in modern Java, but required by this assignment.
@SuppressWarnings("deprecation")
public class CryptogramModel extends java.util.Observable {
    public static final int MAX_COLS = 30;

    private final Random rng = new Random();
    private String plainQuote = "";
    private String cipherQuote = "";
    // guesses: cipher letter -> guessed plain letter (A–Z)
    private final Map<Character, Character> guesses = new HashMap<>();
    private boolean locked = false;

    private static final String[] FALLBACK_QUOTES = new String[] {
        "THE ONLY LIMIT TO OUR REALIZATION OF TOMORROW IS OUR DOUBTS OF TODAY.",
        "WHEN SOMETHING IS IMPORTANT ENOUGH YOU DO IT EVEN IF THE ODDS ARE NOT IN YOUR FAVOR.",
        "IT ALWAYS SEEMS IMPOSSIBLE UNTIL IT IS DONE.",
        "YOU MISS ONE HUNDRED PERCENT OF THE SHOTS YOU DONT TAKE."
    };

    public CryptogramModel() {
        newPuzzle();
    }

    // ===== lifecycle =====
    public void newPuzzle() {
        try {
            this.plainQuote = randomLineFromQuotesTxt();
        } catch (IOException e) {
            this.plainQuote = FALLBACK_QUOTES[rng.nextInt(FALLBACK_QUOTES.length)];
        }
        Map<Character, Character> key = makeDerangementKey(); // plain -> cipher
        this.cipherQuote = encode(plainQuote, key);
        this.guesses.clear();
        this.locked = false;

        setChanged();
        notifyObservers(null); // full rebuild
    }

    public boolean isLocked() { return locked; }

    // ===== state getters =====
    public String getPlainQuote() { return plainQuote; }
    public String getCipherQuote() { return cipherQuote; }
    public Map<Character, Character> getGuesses() { return Collections.unmodifiableMap(guesses); }

    // ===== game actions =====
    /** Set/clear a guess for a cipher letter (A–Z). guessedPlainOrNull==null clears. */
    public void setGuess(char cipherLetter, Character guessedPlainOrNull) {
        if (locked) return;
        char c = Character.toUpperCase(cipherLetter);
        if (!Character.isLetter(c)) return;

        if (guessedPlainOrNull == null) {
            guesses.remove(c);
        } else {
            char p = Character.toUpperCase(guessedPlainOrNull);
            if (!Character.isLetter(p)) return;
            guesses.put(c, p);
        }

        setChanged();
        notifyObservers(new GuessUpdate(c));

        if (isSolved()) {
            locked = true;
            setChanged();
            notifyObservers(new WinUpdate());
        }
    }

    /** True if current guesses exactly decode cipher to original. */
    public boolean isSolved() {
        String O = plainQuote.toUpperCase();
        String E = cipherQuote.toUpperCase();
        for (int i = 0; i < E.length(); i++) {
            char e = E.charAt(i);
            char o = O.charAt(i);
            if (Character.isLetter(e)) {
                Character g = guesses.get(e);
                if (g == null || g != o) return false;
            } else if (o != e) {
                return false;
            }
        }
        return true;
    }

    /** Reveal one correct mapping not yet guessed; returns the hint or null. */
    public Hint provideHint() {
        if (locked) return null;
        List<Character> candidates = new ArrayList<>();
        for (int i = 0; i < cipherQuote.length(); i++) {
            char c = cipherQuote.charAt(i);
            if (!Character.isLetter(c)) continue;
            char correct = Character.toUpperCase(plainQuote.charAt(i));
            Character g = guesses.get(c);
            if (g == null || g != correct) candidates.add(c);
        }
        if (candidates.isEmpty()) return null;
        char chosen = candidates.get(rng.nextInt(candidates.size()));
        char correct = plainForCipher(chosen);
        setGuess(chosen, correct);
        return new Hint(chosen, correct);
    }

    public Map<Character,Integer> frequencyMap() {
        Map<Character,Integer> freq = new TreeMap<>();
        for (char ch = 'A'; ch <= 'Z'; ch++) freq.put(ch, 0);
        for (int i = 0; i < cipherQuote.length(); i++) {
            char c = cipherQuote.charAt(i);
            if (Character.isLetter(c)) freq.put(c, freq.get(c) + 1);
        }
        return freq;
    }

    public char plainForCipher(char cipherLetter) {
        char C = Character.toUpperCase(cipherLetter);
        for (int i = 0; i < cipherQuote.length(); i++) {
            if (cipherQuote.charAt(i) == C) return Character.toUpperCase(plainQuote.charAt(i));
        }
        return C;
    }

    // ===== helpers (adapted from your console implementation) =====
    private static String randomLineFromQuotesTxt() throws IOException {
        File quoteFile = new File("quotes.txt");
        List<String> lines = new ArrayList<>();
        try (Scanner sc = new Scanner(quoteFile)) {
            while (sc.hasNextLine()) {
                String line = sc.nextLine().trim();
                if (!line.isEmpty()) lines.add(line.toUpperCase());
            }
        }
        if (lines.isEmpty()) throw new IOException("quotes.txt is empty.");
        return lines.get(new Random().nextInt(lines.size()));
    }

    /** Build a derangement mapping plain->cipher via shuffle+repair (no fixed points). */
    private static Map<Character, Character> makeDerangementKey() {
        List<Character> letters = new ArrayList<>(26);
        for (char c = 'A'; c <= 'Z'; c++) letters.add(c);
        List<Character> shuffled = new ArrayList<>(letters);
        Random r = new Random();
        while (true) {
            Collections.shuffle(shuffled, r);
            boolean ok = true;
            for (int i = 0; i < 26; i++) if (Objects.equals(letters.get(i), shuffled.get(i))) { ok = false; break; }
            if (ok) break;
            for (int i = 0; i < 26; i++) {
                if (Objects.equals(letters.get(i), shuffled.get(i))) {
                    int j = (i + 1) % 26;
                    char tmp = shuffled.get(i);
                    shuffled.set(i, shuffled.get(j));
                    shuffled.set(j, tmp);
                }
            }
            boolean repaired = true;
            for (int i = 0; i < 26; i++) if (Objects.equals(letters.get(i), shuffled.get(i))) { repaired = false; break; }
            if (repaired) break;
        }
        Map<Character, Character> key = new HashMap<>(26); // HashMap OK per assignment
        for (int i = 0; i < 26; i++) key.put(letters.get(i), shuffled.get(i));
        return key;
    }

    /** Encode plain with key (plain->cipher), preserving case and punctuation. */
    private static String encode(String text, Map<Character,Character> key) {
        char[] out = text.toCharArray();
        for (int i = 0; i < out.length; i++) {
            char ch = out[i];
            char u = Character.toUpperCase(ch);
            if (u >= 'A' && u <= 'Z') {
                Character mapped = key.get(u);
                if (mapped != null) {
                    out[i] = Character.isLowerCase(ch) ? Character.toLowerCase(mapped) : mapped;
                }
            }
        }
        return new String(out);
    }

    // ===== Observer payloads =====
    public static final class GuessUpdate { public final char cipher; public GuessUpdate(char c){this.cipher=c;} }
    public static final class WinUpdate   { /* marker */ }
    public static final class Hint        { public final char cipher, plain; public Hint(char c, char p){this.cipher=c; this.plain=p;} }
}
