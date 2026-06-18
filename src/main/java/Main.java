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

    public static void main(String[] args) throws Exception {

        Scanner scanner = new Scanner(System.in);
        File currentDirectory = new File(System.getProperty("user.dir"));

        while (true) {

            System.out.print("$ ");

            String command = scanner.nextLine();
            String redirectFile = null;

            if (command.contains(" 1> ")) {
                String[] split = command.split(" 1> ", 2);
                command = split[0];
                redirectFile = split[1];
            }

            else if (command.contains(" > ")) {
                String[] split = command.split(" > ", 2);
                command = split[0];
                redirectFile = split[1];
            }

            else if (command.startsWith("echo ")) {
                String[] parts = parseCommand(command);

                String output = "";

                if (parts.length > 1) {
                    output = String.join(" ", Arrays.copyOfRange(parts, 1, parts.length));
                }

                if (redirectFile != null) {
                    try (PrintStream ps = new PrintStream(new FileOutputStream(redirectFile))) {
                    ps.println(output);
                    }
                }

                else {
                    System.out.println(output);
                }
            }

            if (command.equals("exit")) {
                break;
            }

            else if (command.startsWith("type ")) {
                String cmd = command.substring(5);
                
                if (cmd.equals("echo") ||
                    cmd.equals("exit") ||
                    cmd.equals("type") ||
                    cmd.equals("pwd")) {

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

                if (parts.length > 1) {
                    System.out.println(String.join(" ", Arrays.copyOfRange(parts, 1, parts.length)));
                }        
    
                else {
                    System.out.println();
                }
            }

            else if (command.equals("pwd")) {
                System.out.println(currentDirectory.getAbsolutePath());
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
                                pb.redirectOutput(new File(redirectFile));
                                pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                            }

                            else {
                                pb.inheritIO();
                            }

                            Process process = pb.start();
                            process.waitFor();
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

