public class Lexer {
    private final String input;
    private int pos = 0;
    private String curToken;

    public Lexer(String input) {
        this.input = input;
        this.next();
    }

    private String getNumber() {
        StringBuilder sb = new StringBuilder();
        if (pos < input.length() && input.charAt(pos) == '-') {
            sb.append('-');
            ++pos;
        }
        while (pos < input.length()
                && Character.isDigit(input.charAt(pos))) {
            sb.append(input.charAt(pos));
            ++pos;
        }

        return sb.toString();
    }

    private String getExp() {
        //exp(
        pos += 4;
        return "exp(";
    }

    public void next() {
        if (pos >= input.length()) {
            curToken = null;
            return;
        }

        char c = input.charAt(pos);
        if (Character.isDigit(c) || c == '-') {
            curToken = getNumber();
        } else if (c == 'x' || c == 'y') {
            pos += 1;
            curToken = String.valueOf(c);
        } else if (c == '+' || c == '(' || c == ')' || c == '*' || c == '^') {
            pos += 1;
            curToken = String.valueOf(c);
        } else if (c == 'e') {
            curToken = getExp();
        } else {
            // Unknown character, skip it to avoid stalling.
            pos += 1;
            curToken = null;
        }
    }

    public String peek() {
        return this.curToken;
    }
}
