package exceptions;

public class ProblemNotFoundException extends Exception {
    public ProblemNotFoundException(int id) { super("No problem found with ID " + id); }
}
