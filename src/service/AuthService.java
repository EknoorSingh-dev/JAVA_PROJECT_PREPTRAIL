package service;

import dao.UserDao;
import exceptions.AuthenticationException;
import exceptions.InvalidInputException;
import java.util.*;
import model.User;

public class AuthService {
    private HashMap<String, User> users = new HashMap<>();
    private UserDao dao = new UserDao();

    public AuthService() {
        for (User u : dao.loadAll()) users.put(u.getUsername(), u);
        if (!users.containsKey("admin")) save(new User("admin", "admin123", true, 0, null, 0));
        if (!users.containsKey("student1")) save(new User("student1", "student123", false, 0, null, 0));
    }

    public User register(String username, String password) throws InvalidInputException {
        if (username.length() < 3) throw new InvalidInputException("Username must have at least 3 characters");
        if (password.length() < 4) throw new InvalidInputException("Password must have at least 4 characters");
        if (users.containsKey(username)) throw new InvalidInputException("Username already exists");
        User u = new User(username, password, false, 0, null, 0);
        save(u);
        return u;
    }

    public User login(String username, String password) throws AuthenticationException {
        User u = users.get(username);
        if (u == null || !u.getPassword().equals(password)) throw new AuthenticationException("Invalid username or password");
        return u;
    }

    public void save(User u) {
        users.put(u.getUsername(), u);
        dao.save(u);
    }

    public boolean toggleBookmark(User u, int problemId) {
        boolean removed = u.getBookmarks().remove(problemId);
        if (!removed) u.getBookmarks().add(problemId);
        dao.setBookmark(u.getUsername(), problemId, !removed);
        return !removed;
    }

    public ArrayList<User> students() {
        ArrayList<User> list = new ArrayList<>();
        for (User u : users.values()) if (!u.isAdmin()) list.add(u);
        return list;
    }
}
