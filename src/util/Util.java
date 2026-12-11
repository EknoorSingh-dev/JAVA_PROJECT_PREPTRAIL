package util;

import java.util.Scanner;

public class Util {
    private static Scanner sc = new Scanner(System.in);

    public static String readLine(String prompt) {
        System.out.print(prompt);
        if (!sc.hasNextLine()) throw new IllegalStateException("Input closed");
        return sc.nextLine().trim();
    }

    public static String readNonEmpty(String prompt) {
        while (true) {
            String s = readLine(prompt);
            if (!s.isEmpty()) return s;
            System.out.println("This cannot be blank.");
        }
    }

    public static int readInt(String prompt, int min, int max) {
        while (true) {
            try {
                int v = Integer.parseInt(readLine(prompt));
                if (v >= min && v <= max) return v;
            } catch (NumberFormatException e) {
            }
            System.out.println("Enter a number between " + min + " and " + max + ".");
        }
    }

    public static String readMultiline(String prompt) {
        System.out.println(prompt);
        StringBuilder sb = new StringBuilder();
        while (true) {
            if (!sc.hasNextLine()) throw new IllegalStateException("Input closed");
            String line = sc.nextLine();
            if (line.trim().equalsIgnoreCase("END")) break;
            sb.append(line).append("\n");
        }
        return sb.toString().trim();
    }

    public static int wordCount(String text) {
        return text.trim().isEmpty() ? 0 : text.trim().split("\\s+").length;
    }

    public static int countMatches(String text, String[] keywords) {
        int count = 0;
        for (String k : keywords) if (text.toLowerCase().contains(k.toLowerCase())) count++;
        return count;
    }

    public static String missing(String text, String[] keywords) {
        StringBuilder sb = new StringBuilder();
        for (String k : keywords) {
            if (!text.toLowerCase().contains(k.toLowerCase())) sb.append(sb.length() > 0 ? ", " : "").append(k);
        }
        return sb.toString();
    }
}
