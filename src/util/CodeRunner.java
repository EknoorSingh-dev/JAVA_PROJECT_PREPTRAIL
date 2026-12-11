package util;

import java.io.*;
import java.nio.file.*;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import model.TestCase;

public class CodeRunner {
    public static class RunResult {
        public String status;
        public int passed, total;
        public String details;

        public RunResult(String status, int passed, int total, String details) {
            this.status = status;
            this.passed = passed;
            this.total = total;
            this.details = details;
        }

        public boolean isAccepted() { return "ACCEPTED".equals(status); }
    }

    public static RunResult runJava(String code, List<TestCase> cases) {
        if (code == null || code.trim().isEmpty()) {
            return new RunResult("COMPILE_ERROR", 0, cases.size(), "Empty code submitted.");
        }
        String src = prepareSource(code);
        String className = detectClassName(src);
        Path dir = null;
        try {
            dir = Files.createTempDirectory("pt_run_");
            Path javaFile = dir.resolve(className + ".java");
            Files.writeString(javaFile, src);

            Process compile = new ProcessBuilder("javac", javaFile.toString()).directory(dir.toFile()).redirectErrorStream(true).start();
            String compileOut = readAll(compile.getInputStream());
            if (!compile.waitFor(10, TimeUnit.SECONDS)) {
                compile.destroyForcibly();
                return new RunResult("COMPILE_ERROR", 0, cases.size(), "Compilation timed out.");
            }
            if (compile.exitValue() != 0) {
                return new RunResult("COMPILE_ERROR", 0, cases.size(), compileOut.trim());
            }

            int passed = 0;
            String errStatus = null;
            StringBuilder log = new StringBuilder();
            for (int i = 0; i < cases.size(); i++) {
                TestCase tc = cases.get(i);
                Process run = new ProcessBuilder("java", "-cp", dir.toString(), className).directory(dir.toFile()).redirectErrorStream(true).start();
                try (OutputStream os = run.getOutputStream()) {
                    os.write((tc.getInputData() + "\n").getBytes());
                    os.flush();
                }
                if (!run.waitFor(3, TimeUnit.SECONDS)) {
                    run.destroyForcibly();
                    log.append("Case ").append(i + 1).append(": TIME_LIMIT\n");
                    if (errStatus == null) errStatus = "TIME_LIMIT";
                    continue;
                }
                String actual = readAll(run.getInputStream()).replace("\r\n", "\n").trim();
                String expected = tc.getExpectedOutput().replace("\r\n", "\n").trim();
                if (run.exitValue() != 0) {
                    log.append("Case ").append(i + 1).append(": RUNTIME_ERROR -> ").append(actual).append("\n");
                    if (errStatus == null) errStatus = "RUNTIME_ERROR";
                } else if (actual.equals(expected)) {
                    passed++;
                    log.append("Case ").append(i + 1).append(": PASS\n");
                } else {
                    log.append("Case ").append(i + 1).append(": FAIL (expected: ").append(expected).append(", got: ").append(actual).append(")\n");
                }
            }
            String status = passed == cases.size() ? "ACCEPTED" : (errStatus != null ? errStatus : "WRONG_ANSWER");
            return new RunResult(status, passed, cases.size(), log.toString().trim());
        } catch (Exception e) {
            return new RunResult("RUNTIME_ERROR", 0, cases.size(), e.getMessage());
        } finally {
            deleteDir(dir);
        }
    }

    private static String prepareSource(String code) {
        if (!code.contains("class ")) {
            return "import java.util.*;\npublic class Main {\npublic static void main(String[] args) throws Exception {\n"
                    + code + "\n}\n}";
        }
        if (!code.contains("import ")) {
            return "import java.util.*;\n" + code;
        }
        return code;
    }

    private static String detectClassName(String src) {
        Matcher m = Pattern.compile("(?:public\\s+)?class\\s+([A-Za-z_][A-Za-z0-9_]*)").matcher(src);
        return m.find() ? m.group(1) : "Main";
    }

    private static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[1024];
        int len;
        while ((len = in.read(buf)) != -1) out.write(buf, 0, len);
        return out.toString();
    }

    private static void deleteDir(Path dir) {
        if (dir == null) return;
        try {
            Files.walk(dir).sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                try { Files.deleteIfExists(p); } catch (IOException e) { }
            });
        } catch (IOException e) { }
    }
}
