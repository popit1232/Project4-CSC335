import java.util.*;

public class CryptogramTextView {
    private static final int MAX_COLS = 80;

    public static void run(CryptogramController controller, CryptogramModel model, String[] args) {
        Scanner input = new Scanner(System.in);
        printHelp();
        while (true) {
            renderWrapped(controller.cipherQuote(), controller.getGuesses());
            System.out.print("> ");
            String line = input.nextLine().trim();

            if (line.equalsIgnoreCase("exit")) {
                System.out.println("Goodbye!");
                return;
            } else if (line.equalsIgnoreCase("help")) {
                printHelp();
            } else if (line.equalsIgnoreCase("freq")) {
                System.out.println(formatFrequencies(controller.cipherQuote()));
            } else if (line.equalsIgnoreCase("hint")) {
                CryptogramModel.Hint h = controller.hint();
                if (h == null) System.out.println("No more hints available.");
                else System.out.println("Hint: " + h.cipher + " \u2192 " + h.plain);
            } else if (line.matches("(?i)^\\s*[A-Z]\\s*=\\s*[A-Z]\\s*$")) {
                String[] parts = line.split("=");
                char from = Character.toUpperCase(parts[0].trim().charAt(0)); // cipher letter
                char to   = Character.toUpperCase(parts[1].trim().charAt(0)); // guessed plain
                if (validateLetters(from, to)) controller.guess(from, to);
            } else if (line.toLowerCase().startsWith("replace ") && line.toLowerCase().contains(" by ")) {
                String[] t = line.substring(8).split("(?i)\\s+by\\s+");
                if (t.length == 2) {
                    char from = Character.toUpperCase(t[0].trim().charAt(0));
                    char to   = Character.toUpperCase(t[1].trim().charAt(0));
                    if (validateLetters(from, to)) controller.guess(from, to);
                } else {
                    System.out.println("Usage: replace X by Y");
                }
            } else if (line.equalsIgnoreCase("new")) {
                controller.newPuzzle();
            } else {
                System.out.println("Unknown command. Type 'help'.");
            }

            if (model.isLocked()) {
                renderWrapped(controller.cipherQuote(), controller.getGuesses());
                System.out.println("Solved! 🎉");
                System.out.println("Original: " + controller.plainQuote());
                return;
            }
        }
    }

    static void printHelp() {
        System.out.println(
            "Commands:\n" +
            "  replace X by Y   – replace letter X by Y in your guess\n" +
            "  X = Y            – shortcut for the same\n" +
            "  freq             – show letter frequencies in the encrypted text\n" +
            "  hint             – reveal one correct mapping not yet guessed\n" +
            "  new              – new random puzzle\n" +
            "  help             – list commands\n" +
            "  exit             – quit\n"
        );
    }

    private static boolean validateLetters(char from, char to) {
        if (!(from >= 'A' && from <= 'Z' && to >= 'A' && to <= 'Z')) {
            System.out.println("Letters only (A–Z).");
            return false;
        }
        return true;
    }

    private static String formatFrequencies(String text) {
        int[] cnt = new int[26];
        for (char ch : text.toCharArray()) {
            char u = Character.toUpperCase(ch);
            if (u >= 'A' && u <= 'Z') cnt[u - 'A']++;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 26; i++) {
            sb.append((char)('A' + i)).append(": ").append(cnt[i]);
            if (i < 25) sb.append("  ");
            if ((i + 1) % 7 == 0) sb.append("\n");
        }
        return sb.toString().strip();
    }

    private static void renderWrapped(String encoded, Map<Character,Character> guesses) {
        String guessLine = guessesRender(encoded, guesses);
        List<String> encLines   = wrap(encoded, MAX_COLS);
        List<String> guessLines = wrap(guessLine, MAX_COLS);
        int rows = Math.max(encLines.size(), guessLines.size());
        for (int i = 0; i < rows; i++) {
            String g = i < guessLines.size() ? guessLines.get(i) : "";
            String e = i < encLines.size()   ? encLines.get(i)   : "";
            System.out.println(g);
            System.out.println(e);
            System.out.println();
        }
    }

    private static String guessesRender(String encoded, Map<Character,Character> guesses) {
        char[] out = encoded.toCharArray();
        for (int i = 0; i < out.length; i++) {
            char e = out[i];
            char u = Character.toUpperCase(e);
            if (u >= 'A' && u <= 'Z') {
                Character guess = guesses.get(u);
                out[i] = (guess == null) ? '_' : (Character.isLowerCase(e) ? Character.toLowerCase(guess) : guess);
            }
        }
        return new String(out);
    }

    private static List<String> wrap(String s, int width) {
        List<String> out = new ArrayList<>();
        int i = 0, n = s.length();
        while (i < n) {
            int end = Math.min(i + width, n);
            int breakPos = -1;
            for (int j = end - 1; j > i; j--) {
                char c = s.charAt(j);
                if (Character.isWhitespace(c) || isPunct(c)) { breakPos = j + 1; break; }
            }
            if (breakPos == -1 || breakPos <= i) breakPos = end;
            out.add(s.substring(i, breakPos).stripTrailing());
            i = breakPos;
        }
        if (out.isEmpty()) out.add("");
        return out;
    }

    private static boolean isPunct(char c) {
        return ".,;:!?-–—'\"()[]{}".indexOf(c) >= 0;
    }
}
