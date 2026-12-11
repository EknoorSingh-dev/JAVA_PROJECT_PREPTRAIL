package model;

public enum Difficulty {
    EASY(10), MEDIUM(20), HARD(30);

    private int points;

    Difficulty(int points) { this.points = points; }

    public int getPoints() { return points; }
}
