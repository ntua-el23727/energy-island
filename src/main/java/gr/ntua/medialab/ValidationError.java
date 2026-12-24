package gr.ntua.medialab;

// One mistake in the scenario files
public class ValidationError {
    private final String file;    // e.g. "island.json"
    private final String element; // where in the file, e.g. "v1". Empty if it's about the whole file
    private final String message;

    public ValidationError(String file, String element, String message) {
        this.file = file;
        this.element = element;
        this.message = message;
    }

    public String getFile() {
        return file;
    }

    public String getElement() {
        return element;
    }

    public String getMessage() {
        return message;
    }

    // the line we show to the user
    @Override
    public String toString() {
        if (element.isEmpty()) {
            return file + ": " + message;
        }
        return file + ", " + element + ": " + message;
    }
}
