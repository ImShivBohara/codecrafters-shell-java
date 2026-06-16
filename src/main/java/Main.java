import java.nio.file.Paths;
import java.io.IOException;
import java.util.Arrays;
import java.io.File;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {

        Scanner scanner = new Scanner(System.in);
        File currentDirectory = new File(System.getProperty("user.dir"));

        while (true) {

            System.out.print("$ ");

            String command = scanner.nextLine();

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
                System.out.println(command.substring(5));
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
                String[] parts = command.split(" ");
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
                            pb.inheritIO();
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

