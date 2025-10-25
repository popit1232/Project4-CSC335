import javafx.application.Application;

public class Cryptogram {
    public static void main(String[] args) {
        boolean useText = false;
        boolean useGUI = true; // default

        for (String a : args) {
            if ("-text".equalsIgnoreCase(a))   { useText = true;  useGUI = false; }
            if ("-window".equalsIgnoreCase(a)) { useGUI = true;   useText = false; }
        }

        if (useText) {
            CryptogramModel model = new CryptogramModel();
            CryptogramController controller = new CryptogramController(model);
            CryptogramTextView.run(controller, model, args);
        } else {
            Application.launch(CryptogramGUIView.class, args);
        }
    }
}
