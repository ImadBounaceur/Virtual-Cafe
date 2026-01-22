import java.io.*;
import java.net.*;

public class Customer {
    private static final String SERVER_ADDRESS = "localhost";
    private static final int PORT = 19102;

    public static void main(String[] args) {
        try (Socket socket = new Socket(SERVER_ADDRESS, PORT);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true); // Auto-flush enabled
             BufferedReader userInput = new BufferedReader(new InputStreamReader(System.in))) {

            // Welcome Message
            System.out.println(in.readLine());
            System.out.print("Type your name and press Enter: ");
            String name = userInput.readLine();
            out.println(name);
            System.out.println("Your name was sent the server.");
            System.out.println(in.readLine()); // Follow-up message

            while (true) {
                // Display available commands
                System.out.println("Commands(you must follow theses commands): order [item], order status, collect, exit");
                System.out.print("Enter your command: ");
                String command = userInput.readLine().trim();

                if (command.isEmpty()) {
                    out.println("Oups!What did i say to you :) follow the given commands");
                    continue;
                }

                out.println(command);

                if (command.equalsIgnoreCase("exit")) {
                    System.out.println("Exiting café, take care <3 ");
                    break;
                }

                // Process server response
                try {
                    String response;
                    boolean hasResponse = false;
                    while ((response = in.readLine()) != null) {
                        if (response.isEmpty() && hasResponse) {
                            break;
                        }
                        if (!response.isEmpty()) {
                            hasResponse = true;
                            System.out.println(response);
                        }
                    }
                } catch (IOException e) {
                    System.err.println("server error check the PORT number and make sure to run the Brista.java first " + e.getMessage());
                    break;
                }

                System.out.println();
            }
        } catch (IOException e) {
            System.err.println("server error check the PORT number and make sure to run the Brista.java first  " + e.getMessage());
        }
    }
}
