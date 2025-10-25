import java.util.Map;

/** Thin controller shared by GUI and Text views. */
public class CryptogramController {
    private final CryptogramModel model;

    public CryptogramController(CryptogramModel model) { this.model = model; }

    // actions
    public void newPuzzle() { model.newPuzzle(); }
    public void guess(char cipherLetter, Character plainOrNull) { model.setGuess(cipherLetter, plainOrNull); }
    public CryptogramModel.Hint hint() { return model.provideHint(); }

    // queries
    public boolean isLocked() { return model.isLocked(); }
    public String cipherQuote() { return model.getCipherQuote(); }
    public String plainQuote() { return model.getPlainQuote(); }
    public Map<Character,Integer> frequencies() { return model.frequencyMap(); }
    public Map<Character,Character> getGuesses() { return model.getGuesses(); }
}
