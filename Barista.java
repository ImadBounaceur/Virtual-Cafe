//Libraries that i used 
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;


//-------------------------------------------Main class of the server where everything will be here------------------------------------------------------------------//

public class Barista {
    private static final int PORT = 19102;
    private static final ConcurrentHashMap<String, ClientHandler> clients = new ConcurrentHashMap<>();
    // Getter for accessing the clients map
    
    public static Map<String, ClientHandler> GetClients() {
        return clients; 
    }

    public static void main(String[] args) {
        System.out.println("* Barista Server Starting *");
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            // Infinite loop to accept client connections
            while (true) {
                Socket clientSocket = serverSocket.accept();// Wait for a client to connect
                new Thread(new ClientHandler(clientSocket)).start();// Handle each client in a separate thread
            }
        } catch (IOException e) {
            System.err.println("Server error check the PORT number and make sure to run the Brista.java first " + e.getMessage());
        }
    }
}

//------------------------------------------------------------The client Handler class to handle client connections----------------------------------------------------------------------//

class ClientHandler implements Runnable {
    final private Socket socket;// Client's socket connection
    private String clientName;
    
    
    // Constructor to initialize the client handler with a socket
    public ClientHandler(Socket socket) {
        this.socket = socket;
    }
    // Reference to the main clients map from Barista class
    private static final Map<String, ClientHandler> clients = Barista.GetClients();
    // Concurrent maps to manage orders at different stages
    private static final Map<String, Map<String, Integer>> waitingArea = new ConcurrentHashMap<>();
    private static final Map<String, Map<String, Integer>> brewingArea = new ConcurrentHashMap<>();
    private static final Map<String, Map<String, Integer>> trayArea = new ConcurrentHashMap<>();
    private static final Semaphore teaSlots = new Semaphore(2); //limit the brewing capacity 
    private static final Semaphore coffeeSlots = new Semaphore(2); //limit the brewing capacity 
    
    @Override
    public void run() {
        try (
            // Setting up input and output streams for communication
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true)
        ) {
            out.println("Welcome to the virtual café, May i get your name please :");
            clientName = in.readLine();

            // Register client in the clients map
            if (clientName != null && !clientName.isEmpty()) {
                clients.put(clientName, this);
                System.out.println("* Barista Log * New client connected: " + clientName);
            }

            out.println("Welcome, " + clientName + ", to our Café! May I have your order, please?");
            String command;

            while ((command = in.readLine()) != null) {
                command = command.trim().toLowerCase(); 
                System.out.println("* Barista Log * Received: " + command + " from " + clientName);

                // Match command with the corresponding actions example: collect = collection of order
                if (command.equalsIgnoreCase("order status")) {
                    sendOrderStatus(out);
                } else if (command.startsWith("order")) {
                    handleOrder(command, out);
                } else if (command.equalsIgnoreCase("collect")) {
                    handleCollect(out); 
                } else if (command.equalsIgnoreCase("exit")) {
                    System.out.println("* Barista Log * " + clientName + " has left the café.");
                    break;
                } else {
                    out.println("Oups!What did i say to you :) follow the given commands");
                    out.println(); // Ensure proper termination of response
                    out.flush();
                }
            }
        } catch (IOException e) {
            System.err.println("Connection error with client: " + clientName);
        } finally {
            // Remove the client from the clients map when they disconnect + remove any order they put//
            if (clientName != null && !clientName.isEmpty()) {
                clients.remove(clientName);
                waitingArea.remove(clientName);
                brewingArea.remove(clientName);
                trayArea.remove(clientName);
                System.out.println("* Barista Log * Client disconnected: " + clientName);
            }
        }
    }

//--------------------------------------------------------------This method to handle the orders-------------------------------------------------------------//

    // Handle new orders
    private void handleOrder(String command, PrintWriter out) {
        try {
            // Parse the order details
            Map<String, Integer> orderItems = parseOrder(command.substring(6).trim());
    
            // Add items to the waiting area
            waitingArea.putIfAbsent(clientName, new ConcurrentHashMap<>());
            for (Map.Entry<String, Integer> entry : orderItems.entrySet()) {
                waitingArea.get(clientName).merge(entry.getKey(), entry.getValue(), Integer::sum);
            }
            CurrentState();
    
            out.println("Order received for " + clientName + ": " + formatStatus("", orderItems).trim());
            out.println();
            out.flush();
            System.out.println("* Barista Log * " + clientName + " placed an order: " + orderItems);
    
            // Start brewing in a separate thread
            new Thread(() -> {
                for (Map.Entry<String, Integer> entry : orderItems.entrySet()) {
                    for (int i = 0; i < entry.getValue(); i++) {
                        simulateBrewing(entry.getKey());
                    }
                }
            }).start();
        } catch (IllegalArgumentException e) {
            // Handle invalid order format or quantity
            out.println("Error: " + e.getMessage());
            out.println();
            out.flush();
            System.err.println("* Barista Log * Invalid order from " + clientName + ": " + e.getMessage());
        }
    }

//--------------------------------------------------This method to handle collection of the order---------------------------------------------------------//   
    
    private void handleCollect(PrintWriter out) {
        synchronized (trayArea) {
            if (trayArea.containsKey(clientName)) {
                Map<String, Integer> completedOrder = trayArea.get(clientName);

                if (completedOrder != null && !completedOrder.isEmpty()) {
                    // Collect only the available items in the tray
                    Map<String, Integer> collectedItems = new HashMap<>(completedOrder);

                    // Deduct collected items from the tray
                    collectedItems.forEach((item, quantity) -> {
                        trayArea.get(clientName).merge(item, -quantity, Integer::sum);
                        if (trayArea.get(clientName).get(item) <= 0) {
                            trayArea.get(clientName).remove(item); // Remove empty entries
                        }
                    });

                    // If tray is empty after collection, remove client from trayArea
                    if (trayArea.get(clientName).isEmpty()) {
                        trayArea.remove(clientName);
                    }

                    out.println("You have collected the following items:\n" + formatStatus("", collectedItems).trim());
                    System.out.println("* Barista Log * " + clientName + " collected: " + collectedItems);
                } 
            } else {
                out.println("Sorry but you have no orders ready to collect.");
                System.out.println("* Barista Log * " + clientName + " attempted to collect, but no tray exists.");
            }
        }

        out.println();
        out.flush();
    }

//----------------------------------------------------------This method to send the order status--------------------------------------------------------------------------//
    
    // Order status method remains unchanged
    private final Object lock = new Object(); // Shared lock object

private void sendOrderStatus(PrintWriter out) {
    synchronized (lock) {
        StringBuilder status = new StringBuilder("Order status for " + clientName + ":\n");

        if (waitingArea.containsKey(clientName)) {
            status.append(formatStatus("In waiting area", waitingArea.get(clientName)));
        }
        if (brewingArea.containsKey(clientName)) {
            status.append(formatStatus("Being prepared", brewingArea.get(clientName)));
        }
        if (trayArea.containsKey(clientName)) {
            status.append(formatStatus("Ready for collection", trayArea.get(clientName)));
        }

        if (status.toString().equals("Order status for " + clientName + ":\n")) {
            status.append("You don't have any orders.\n");
        }

        out.println(status.toString());
        out.println(); // Ensure proper response formatting
        out.flush();
        System.out.println("* Barista Log * Order status sent to " + clientName);
    }
}

    
    

    private String formatStatus(String area, Map<String, Integer> items) {
        if (items == null || items.isEmpty()) return "";
        StringBuilder result = new StringBuilder(area.isEmpty() ? "" : "- " + area + ":\n");
        for (Map.Entry<String, Integer> entry : items.entrySet()) {
            result.append("  ").append(entry.getValue()).append(" ").append(entry.getKey()).append("\n");
        }
        return result.toString();
    }

//------------------------------------------------------------------------This method is to parseorders----------------------------------------------------------//

    private Map<String, Integer> parseOrder(String orderDetails) {
        Map<String, Integer> items = new HashMap<>();
        String[] parts = orderDetails.split(" and ");
        for (String part : parts) {
            String normalized = part.trim().toLowerCase();
    
            // Ensure the input has a valid format: "<quantity> <item>"
            if (!normalized.matches("\\d+\\s+[a-zA-Z]+")) {
                throw new IllegalArgumentException("I didn't catch that! follow this:'order [number] [item]', example: 'order 2 tea' or 'order 3 coffee'.");

            }
    
            int quantity = Integer.parseInt(normalized.split(" ")[0]);
            String item = normalized.substring(normalized.indexOf(" ") + 1);
    
            if (item.endsWith("s")) { // Standardize plural forms
                item = item.substring(0, item.length() - 1);
            }
    
            if (quantity <= 0) {
                throw new IllegalArgumentException("Quantity must be a positive number.");
            }
    
            items.merge(item, quantity, Integer::sum);
        }
        return items;
    }
    
//-----------------------------------------------------------This method is to simulate the brewing are---------------------------------------------------------------------//
    
    private void simulateBrewing(String orderDetails) {
        String[] items = orderDetails.split(" and ");
        for (String item : items) {
            String normalizedItem = item.trim().toLowerCase();
            if (normalizedItem.contains("tea")) {
                new Thread(() -> processBrewing("tea", teaSlots)).start();
            } else if (normalizedItem.contains("coffee")) {
                new Thread(() -> processBrewing("coffee", coffeeSlots)).start();
            }
        }
    }
   
//-----------------------------------------------------------This method is to process the brewing and handle some tasks----------------------------------------------------------------//

    private void processBrewing(String type, Semaphore slots) {
        try {
            slots.acquire(); // Acquire a brewing slot
            synchronized (brewingArea) {
                brewingArea.putIfAbsent(clientName, new ConcurrentHashMap<>());
                brewingArea.get(clientName).merge(type, 1, Integer::sum);
            }
            synchronized (waitingArea) {
                Map<String, Integer> clientWaitingItems = waitingArea.get(clientName);
                if (clientWaitingItems != null) {
                    clientWaitingItems.merge(type, -1, Integer::sum);
                    clientWaitingItems.values().removeIf(v -> v <= 0); // Remove zero-quantity items
                    if (clientWaitingItems.isEmpty()) {
                        waitingArea.remove(clientName);
                    }
                }
            }
            CurrentState();
    
            // Simulate brewing time
            int brewTime = type.equals("tea") ? 30000 : 45000; // Tea: 30s, Coffee: 45s
            Thread.sleep(brewTime);
    
            synchronized (brewingArea) {
                brewingArea.get(clientName).merge(type, -1, Integer::sum);
                brewingArea.get(clientName).values().removeIf(v -> v <= 0); // Clean up brewing area
                if (brewingArea.get(clientName).isEmpty()) {
                    brewingArea.remove(clientName);
                }
            }
    
            synchronized (trayArea) {
                trayArea.putIfAbsent(clientName, new ConcurrentHashMap<>());
                trayArea.get(clientName).merge(type, 1, Integer::sum);
            }
            CurrentState();
    
            System.out.println("* Barista Log * Completed " + type + " for " + clientName);
    
        } catch (InterruptedException e) {
            System.err.println("Brewing interrupted for " + clientName);
        } finally {
            slots.release(); // Release brewing slot
        }
    }
    
//-----------------------------------------------------------This method is to process The current state in thhe serveur's terminal---------------------------------------------------------------------// 

    private static String lastLoggedState = "";

    private void CurrentState() {
        synchronized (System.out) {
            StringBuilder currentState = new StringBuilder();
            currentState.append("* Barista Log * Current State :::\n");
            currentState.append("Clients sitting in the café: ").append(clients.size()).append("\n");
            currentState.append("Clients Waiting for Orders: ")
                        .append(waitingArea.values().stream().filter(map -> !map.isEmpty()).count())
                        .append("\n");
            currentState.append("Waiting Area: ").append(formatArea(waitingArea)).append("\n");
            currentState.append("Brewing Area: ").append(formatArea(brewingArea)).append("\n");
            currentState.append("Tray Area: ").append(formatArea(trayArea)).append("\n");

            String stateStr = currentState.toString();
            if (!stateStr.equals(lastLoggedState)) { // Log only if the state changes
                System.out.print(stateStr);
                lastLoggedState = stateStr;
            }
        }
    }

    // Helper method to format area of the Currentstatus
    private String formatArea(Map<String, Map<String, Integer>> area) {
        StringBuilder result = new StringBuilder();
        area.forEach((client, items) -> {
            result.append(client).append(":\n");
            items.forEach((item, quantity) -> 
                result.append("  ").append(quantity).append(" ").append(item).append("\n"));
        });
        return result.length() > 0 ? result.toString() : "0";
    }
}

//-------------------------------------------------------------------------The end of the code----------------------------------------------------------------------------------------------------------// 
