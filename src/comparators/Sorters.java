package comparators;

import java.util.Comparator;
import model.Problem;
import model.User;

public class Sorters {
    public static class ProblemByTitle implements Comparator<Problem> {
        public int compare(Problem a, Problem b) { return a.getTitle().compareToIgnoreCase(b.getTitle()); }
    }

    public static class ProblemByDifficulty implements Comparator<Problem> {
        public int compare(Problem a, Problem b) {
            if (a.getDifficulty() != b.getDifficulty()) return a.getDifficulty().compareTo(b.getDifficulty());
            return a.getId() - b.getId();
        }
    }

    public static class ProblemByTopic implements Comparator<Problem> {
        public int compare(Problem a, Problem b) {
            int result = a.getTopic().compareToIgnoreCase(b.getTopic());
            return result != 0 ? result : a.getTitle().compareToIgnoreCase(b.getTitle());
        }
    }

    public static class UserByPoints implements Comparator<User> {
        public int compare(User a, User b) {
            if (a.getPoints() != b.getPoints()) return b.getPoints() - a.getPoints();
            if (a.getStreak() != b.getStreak()) return b.getStreak() - a.getStreak();
            return a.getUsername().compareTo(b.getUsername());
        }
    }
}
