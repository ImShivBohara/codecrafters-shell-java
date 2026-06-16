import java.nio.file.Paths;
import java.io.IOException;
import java.util.Arrays;
import java.io.File;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {

        Scanner scanner = new Scanner(System.in);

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
                System.out.println(Paths.get("").toAbsolutePath().normalize());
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

