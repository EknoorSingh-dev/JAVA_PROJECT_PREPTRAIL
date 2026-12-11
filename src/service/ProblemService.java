package service;

import dao.DatabaseManager;
import dao.ProblemDao;
import exceptions.InvalidInputException;
import exceptions.ProblemNotFoundException;
import java.util.*;
import java.util.stream.Collectors;
import model.CodingProblem;
import model.Difficulty;
import model.Problem;
import model.TestCase;

public class ProblemService {
    @FunctionalInterface
    public interface ProblemCheck {
        boolean test(Problem p);
    }

    private ArrayList<Problem> problems = new ArrayList<>();
    private HashMap<Integer, Problem> byId = new HashMap<>();
    private ProblemDao dao = new ProblemDao();
    private int nextId = 1;

    public ProblemService() {
        loadFromDb();
        if (problems.isEmpty() && DatabaseManager.isConnected()) {
            DatabaseManager.runSqlFile("seed.sql");
            loadFromDb();
        }
    }

    private void loadFromDb() {
        problems.clear();
        byId.clear();
        for (Problem p : dao.loadAll()) {
            problems.add(p);
            byId.put(p.getId(), p);
            nextId = Math.max(nextId, p.getId() + 1);
        }
    }

    public Problem add(String type, String title, String topic, String language, Difficulty d,
                       String statement, String answer, String extra) throws InvalidInputException {
        Problem p = Problem.create(type, nextId, title, topic, language, d, statement, answer, extra);
        nextId++;
        problems.add(p);
        byId.put(p.getId(), p);
        dao.save(p);
        return p;
    }

    public Problem addCoding(String title, String topic, String language, Difficulty d,
                             String statement, String key, List<TestCase> cases) throws InvalidInputException {
        Problem p = Problem.create("CODING", nextId, title, topic, language, d, statement, key, "");
        nextId++;
        if (p instanceof CodingProblem) {
            CodingProblem cp = (CodingProblem) p;
            for (TestCase tc : cases) cp.addTestCase(tc);
        }
        problems.add(p);
        byId.put(p.getId(), p);
        dao.save(p);
        return p;
    }

    public Problem find(int id) throws ProblemNotFoundException {
        Problem p = byId.get(id);
        if (p == null) throw new ProblemNotFoundException(id);
        return p;
    }

    public void delete(int id) throws ProblemNotFoundException {
        find(id);
        Iterator<Problem> it = problems.iterator();
        while (it.hasNext()) if (it.next().getId() == id) it.remove();
        byId.remove(id);
        dao.delete(id);
    }

    public ArrayList<Problem> all() { return problems; }

    public ArrayList<Problem> matching(ProblemCheck check) {
        return problems.stream().filter(check::test).collect(Collectors.toCollection(ArrayList::new));
    }

    public ArrayList<Problem> sorted(Comparator<Problem> c) {
        return problems.stream().sorted(c).collect(Collectors.toCollection(ArrayList::new));
    }

    public ArrayList<Problem> filter(String type, String language, String topic, String difficulty, String keyword) {
        String kw = keyword.toLowerCase();
        return matching(p -> (type.isEmpty() || p.getType().equalsIgnoreCase(type))
                && (language.isEmpty() || p.getLanguage().equalsIgnoreCase(language))
                && (topic.isEmpty() || p.getTopic().equalsIgnoreCase(topic))
                && (difficulty.isEmpty() || p.getDifficulty().name().equalsIgnoreCase(difficulty))
                && (kw.isEmpty() || p.getTitle().toLowerCase().contains(kw) || p.getStatement().toLowerCase().contains(kw)));
    }

    public TreeSet<String> topics() {
        return problems.stream().map(Problem::getTopic).distinct().collect(Collectors.toCollection(TreeSet::new));
    }

    public TreeSet<String> languages() {
        return problems.stream().map(Problem::getLanguage).distinct().collect(Collectors.toCollection(TreeSet::new));
    }

    public LinkedHashMap<String, Long> typeCounts() {
        LinkedHashMap<String, Long> map = new LinkedHashMap<>();
        map.put("MCQ", problems.stream().filter(p -> p.getType().equals("MCQ")).count());
        map.put("CODING", problems.stream().filter(p -> p.getType().equals("CODING")).count());
        map.put("APTITUDE", problems.stream().filter(p -> p.getType().equals("APTITUDE")).count());
        return map;
    }

    public ArrayList<Problem> unsolvedFor(String username, PracticeService practice, model.User user) {
        if (DatabaseManager.isConnected()) {
            ArrayList<Problem> list = new ArrayList<>();
            for (int id : dao.unsolvedIds(username)) {
                Problem p = byId.get(id);
                if (p != null) list.add(p);
            }
            return list;
        }
        return matching(p -> !practice.hasSolved(user, p.getId()));
    }

    public ArrayList<String> problemAcceptanceStats() { return dao.problemAcceptanceStats(); }
}
