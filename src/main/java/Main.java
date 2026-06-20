import java.nio.file.Paths;
import java.io.IOException;
import java.util.Arrays;
import java.io.File;
import java.util.Scanner;
import java.io.PrintStream;
import java.io.FileOutputStream;

public class Main {
    private static String[] parseCommand(String command) {
        java.util.ArrayList<String> tokens = new java.util.ArrayList<>();

        StringBuilder current = new StringBuilder();

        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;

        for (int i = 0; i < command.length(); i++) {
            char ch = command.charAt(i);

            if (ch == '\\' && !inSingleQuotes && !inDoubleQuotes) {
                if (i + 1 < command.length()) {
                    current.append(command.charAt(i + 1));
                    i++;
                }

                continue;
            }

            if (ch == '\\' && inDoubleQuotes) {
                if (i + 1 < command.length()) {
                    char next = command.charAt(i + 1);

                    if (next == '"' || next == '\\') {
                        current.append(next);
                        i++;
                    }

                    else {
                        current.append('\\');
                    }
                }

                else {
                    current.append('\\');
                }

                continue;
            }

            if (ch == '\'' && !inDoubleQuotes) {
                inSingleQuotes = !inSingleQuotes;
            }

            else if (ch == '"' && !inSingleQuotes) {
                inDoubleQuotes = !inDoubleQuotes;
            }

            else if (Character.isWhitespace(ch)
                    && !inSingleQuotes
                    && !inDoubleQuotes) {

                if (current.length() > 0) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
            }

            else {
                current.append(ch);
            }
        }

        if (current.length() > 0) {
            tokens.add(current.toString());
        }

        return tokens.toArray(new String[0]);
    }

    private static class Job {
        int jobNumber;
        Process process;
        String command;

        Job(int jobNumber, Process process, String command) {
            this.jobNumber = jobNumber;
            this.process = process;
            this.command = command;
        }
    }

    private static int getNextJobNumber(java.util.ArrayList<Job> jobs) {
        int jobNumber = 1;

        while (true) {
            boolean used = false;

            for (Job job : jobs) {
                if (job.jobNumber == jobNumber) {
                    used = true;
                    break;
                }
            }

            if (!used) {
                return jobNumber;
            }

            jobNumber++;
        }
    }

    private static void reapJobs(java.util.ArrayList<Job> jobs) {
        int size = jobs.size();

        java.util.ArrayList<Job> completedJobs = new java.util.ArrayList<>();

        for (int i = 0; i < size; i++) {
            Job job = jobs.get(i);

            if (!job.process.isAlive()) {
                char marker = ' ';

                if (i == size - 1) {
                    marker = '+';
                }

                else if (i == size - 2) {
                    marker = '-';
                }

                String doneCommand = job.command;

                if (doneCommand.endsWith(" &")) {
                    doneCommand = doneCommand.substring(0, doneCommand.length() - 2);
                }

                System.out.printf(
                        "[%d]%c  %-24s%s%n",
                        job.jobNumber,
                        marker,
                        "Done",
                        doneCommand);

                completedJobs.add(job);
            }
        }

        jobs.removeAll(completedJobs);
    }

        private static boolean isBuiltin(String command) {
        return command.equals("echo")
                || command.equals("type")
                || command.equals("pwd")
                || command.equals("cd")
                || command.equals("exit")
                || command.equals("jobs");
    }

    public static void main(String[] args) throws Exception {

        Scanner scanner = new Scanner(System.in);
        File currentDirectory = new File(System.getProperty("user.dir"));
        java.util.ArrayList<Job> jobs = new java.util.ArrayList<>();

        while (true) {
            reapJobs(jobs);
            System.out.print("$ ");

            String command = scanner.nextLine();

                        if (command.contains(" | ")) {
                String[] pipelineParts = command.split(" \\| ");

                String[] lastParts =
                        parseCommand(pipelineParts[pipelineParts.length - 1].trim());

                if (lastParts.length > 0 && isBuiltin(lastParts[0])) {

                    if (lastParts[0].equals("echo")) {
                        if (lastParts.length > 1) {
                            System.out.println(
                                    String.join(
                                            " ",
                                            Arrays.copyOfRange(
                                                    lastParts,
                                                    1,
                                                    lastParts.length)));
                        } else {
                            System.out.println();
                        }
                    }

                    else if (lastParts[0].equals("type")) {
                        if (lastParts.length > 1) {
                            String cmd = lastParts[1];

                            if (isBuiltin(cmd)) {
                                System.out.println(cmd + " is a shell builtin");
                            }

                            else {
                                String pathEnv = System.getenv("PATH");
                                String[] paths = pathEnv.split(File.pathSeparator);

                                boolean found = false;

                                for (String path : paths) {
                                    File file = new File(path, cmd);

                                    if (file.exists() && file.canExecute()) {
                                        System.out.println(
                                                cmd + " is " + file.getAbsolutePath());
                                        found = true;
                                        break;
                                    }
                                }

                                if (!found) {
                                    System.out.println(cmd + ": not found");
                                }
                            }
                        }
                    }

                    continue;
                }

                java.util.List<ProcessBuilder> builders =
                        new java.util.ArrayList<>();

                for (String part : pipelineParts) {
                    String[] cmdParts = parseCommand(part.trim());

                    ProcessBuilder pb = new ProcessBuilder(cmdParts);
                    pb.directory(currentDirectory);
                    pb.redirectError(ProcessBuilder.Redirect.INHERIT);

                    builders.add(pb);
                }

                builders.get(0).redirectInput(ProcessBuilder.Redirect.INHERIT);
                builders.get(builders.size() - 1)
                        .redirectOutput(ProcessBuilder.Redirect.INHERIT);

                try {
                    java.util.List<Process> processes =
                            ProcessBuilder.startPipeline(builders);

                    for (int i = processes.size() - 1; i >= 0; i--) {
                        processes.get(i).waitFor();
                    }
                }

                catch (IOException | InterruptedException e) {
                    e.printStackTrace();
                }

                continue;
            }

            String redirectFile = null;
            String errorRedirectFile = null;
            boolean appendStdout = false;
            boolean appendStderr = false;

            if (command.contains(" 2>> ")) {
                String[] split = command.split(" 2>> ", 2);
                command = split[0];
                errorRedirectFile = split[1];
                appendStderr = true;
            }

            if (command.contains(" 1>> ")) {
                String[] split = command.split(" 1>> ", 2);
                command = split[0];
                redirectFile = split[1];
                appendStdout = true;
            }

            else if (command.contains(" >> ")) {
                String[] split = command.split(" >> ", 2);
                command = split[0];
                redirectFile = split[1];
                appendStdout = true;
            }

            else if (command.contains(" 2> ")) {
                String[] split = command.split(" 2> ", 2);
                command = split[0];
                errorRedirectFile = split[1];
            }

            else if (command.contains(" 1> ")) {
                String[] split = command.split(" 1> ", 2);
                command = split[0];
                redirectFile = split[1];
            }

            else if (command.contains(" > ")) {
                String[] split = command.split(" > ", 2);
                command = split[0];
                redirectFile = split[1];
            }

            if (command.equals("exit")) {
                break;
            }

            else if (command.startsWith("type ")) {
                String cmd = command.substring(5);

                if (cmd.equals("echo") ||
                        cmd.equals("exit") ||
                        cmd.equals("type") ||
                        cmd.equals("pwd") ||
                        cmd.equals("jobs")) {

                    System.out.println(cmd + " is a shell builtin");
                }

                else {
                    String pathEnv = System.getenv("PATH");
                    String[] paths = pathEnv.split(File.pathSeparator);
                    boolean found = false;

                    for (String path : paths) {
                        File file = new File(path, cmd);

                        if (file.exists() && file.canExecute()) {
                            System.out.println(cmd + " is " + file.getAbsolutePath());
                            found = true;
                            break;
                        }
                    }

                    if (!found) {
                        System.out.println(cmd + ": not found");
                    }
                }
            }

            else if (command.startsWith("echo ")) {
                String[] parts = parseCommand(command);

                String output = "";

                if (parts.length > 1) {
                    output = String.join(" ", Arrays.copyOfRange(parts, 1, parts.length));
                }

                if (redirectFile != null) {
                    try (PrintStream ps = new PrintStream(
                            new FileOutputStream(redirectFile, appendStdout))) {
                        ps.println(output);
                    }
                }

                else {
                    System.out.println(output);
                }

                if (errorRedirectFile != null) {
                    new PrintStream(new FileOutputStream(errorRedirectFile)).close();
                }
            }

            else if (command.equals("pwd")) {
                System.out.println(currentDirectory.getAbsolutePath());
            }

            else if (command.equals("jobs")) {
                int size = jobs.size();
                java.util.ArrayList<Job> completedJobs = new java.util.ArrayList<>();

                for (int i = 0; i < size; i++) {
                    Job job = jobs.get(i);

                    char marker = ' ';
                    if (i == size - 1)
                        marker = '+';
                    else if (i == size - 2)
                        marker = '-';

                    if (!job.process.isAlive()) {
                        String doneCommand = job.command;
                        if (doneCommand.endsWith(" &")) {
                            doneCommand = doneCommand.substring(0, doneCommand.length() - 2);
                        }
                        System.out.printf("[%d]%c  %-24s%s%n", job.jobNumber, marker, "Done", doneCommand);
                        completedJobs.add(job);
                    } else {
                        System.out.printf("[%d]%c  %-24s%s%n", job.jobNumber, marker, "Running", job.command);
                    }
                }

                jobs.removeAll(completedJobs);
            }

            else if (command.startsWith("cd ")) {
                String path = command.substring(3);

                File newDirectory;

                if (path.equals("~")) {
                    newDirectory = new File(System.getenv("HOME"));
                }

                else if (path.startsWith("/")) {
                    newDirectory = new File(path);
                }

                else {
                    newDirectory = new File(currentDirectory, path);
                }

                newDirectory = newDirectory.getCanonicalFile();

                if (newDirectory.exists() && newDirectory.isDirectory()) {
                    currentDirectory = newDirectory;
                }

                else {
                    System.out.println("cd: " + path + ": No such file or directory");
                }
            }

            else {
                String[] parts = parseCommand(command);

                boolean background = false;

                if (parts.length > 0 && parts[parts.length - 1].equals("&")) {
                    background = true;
                    parts = Arrays.copyOf(parts, parts.length - 1);
                }

                String program = parts[0];
                String pathEnv = System.getenv("PATH");
                String[] paths = pathEnv.split(File.pathSeparator);
                boolean found = false;

                for (String path : paths) {
                    File file = new File(path, program);

                    if (file.exists() && file.canExecute()) {
                        try {
                            ProcessBuilder pb = new ProcessBuilder(parts);
                            pb.directory(currentDirectory);

                            if (redirectFile != null) {
                                if (appendStdout) {
                                    pb.redirectOutput(ProcessBuilder.Redirect.appendTo(new File(redirectFile)));
                                }

                                else {
                                    pb.redirectOutput(new File(redirectFile));
                                }

                                pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                            }

                            else if (errorRedirectFile != null) {
                                if (appendStderr) {
                                    pb.redirectError(
                                            ProcessBuilder.Redirect.appendTo(
                                                    new File(errorRedirectFile)));
                                }

                                else {
                                    pb.redirectError(new File(errorRedirectFile));
                                }

                                pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                            }

                            else {
                                pb.inheritIO();
                            }

                            Process process = pb.start();

                            if (background) {
                                int jobNumber = getNextJobNumber(jobs);

                                System.out.println("[" + jobNumber + "] " + process.pid());

                                jobs.add(
                                        new Job(
                                                jobNumber,
                                                process,
                                                command));
                            }

                            else {
                                process.waitFor();
                            }
                        }

                        catch (IOException | InterruptedException e) {
                            e.printStackTrace();
                        }

                        found = true;
                        break;
                    }
                }

                if (!found) {
                    System.out.println(command + ": command not found");
                }
            }
        }
    }
}
