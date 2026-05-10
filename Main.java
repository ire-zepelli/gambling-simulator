import java.io.*;
import java.util.*;

public class Main {
    private static final String USERS_FILE = "users.txt";

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        UserManager userManager = new UserManager(USERS_FILE);
        Player currentPlayer = null;

        System.out.println("=== WELCOME TO THE BINGOPLUS CLI CASINO ===");

        while (currentPlayer == null) {
            System.out.println("\n1. Login");
            System.out.println("2. Register");
            System.out.println("3. Exit");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine();

            if (choice.equals("1")) {
                System.out.print("Username: ");
                String username = scanner.nextLine();
                System.out.print("Password: ");
                String password = scanner.nextLine();
                currentPlayer = userManager.login(username, password);
                if (currentPlayer == null) {
                    System.out.println("[!] Invalid username or password.");
                }
            } else if (choice.equals("2")) {
                System.out.print("Choose Username: ");
                String username = scanner.nextLine();
                System.out.print("Choose Password: ");
                String password = scanner.nextLine();
                if (userManager.register(username, password)) {
                    System.out.println("[✓] Registration successful! Please login.");
                } else {
                    System.out.println("[!] Username already exists.");
                }
            } else if (choice.equals("3")) {
                System.out.println("Goodbye!");
                System.exit(0);
            } else {
                System.out.println("[!] Invalid option.");
            }
        }

        SlotMachine slotMachine = new SlotMachine();
        Roulette roulette = new Roulette();
        CoinFlip coinFlip = new CoinFlip();

        while (true) {
            System.out.println("\n--- MAIN MENU ---");
            System.out.println("Player: " + currentPlayer.getName() + " | Balance: " + currentPlayer.getBalance());
            System.out.println("1. Play Slot Machine");
            System.out.println("2. Play Roulette");
            System.out.println("3. Play Coin Flip");
            System.out.println("4. Check Balance");
            System.out.println("5. Top Up Balance");
            System.out.println("6. Logout & Save");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine();
            Game selectedGame = null;

            if (choice.equals("1"))
                selectedGame = slotMachine;
            else if (choice.equals("2"))
                selectedGame = roulette;
            else if (choice.equals("3"))
                selectedGame = coinFlip;
            else if (choice.equals("4")) {
                System.out.println("[$] Current Balance: " + currentPlayer.getBalance() + " coins");
                continue;
            } else if (choice.equals("5")) {
                System.out.print("Enter amount to top up: ");
                try {
                    int amount = Integer.parseInt(scanner.nextLine());
                    if (amount > 0) {
                        currentPlayer.addBalance(amount);
                        userManager.saveUser(currentPlayer);
                        System.out.println("[✓] Successfully topped up " + amount + " coins!");
                    } else {
                        System.out.println("[!] Amount must be positive.");
                    }
                } catch (NumberFormatException e) {
                    System.out.println("[!] Invalid input. Please enter a valid number.");
                }
                continue;
            } else if (choice.equals("6")) {
                userManager.saveUser(currentPlayer);
                System.out.println("Logged out. Progress saved. Goodbye!");
                break;
            } else {
                System.out.println("[!] Invalid option. Try again.");
                continue;
            }

            if (selectedGame != null) {
                if (currentPlayer.getBalance() <= 0) {
                    System.out.println("[!] You have no coins left! Please top up to continue.");
                    continue;
                }

                ((Playable) selectedGame).startGame();
                System.out.print("Enter bet amount: ");
                try {
                    int bet = Integer.parseInt(scanner.nextLine());

                    if (selectedGame.validateBet(bet, currentPlayer)) {
                        selectedGame.betAmount = bet;
                        currentPlayer.deductBalance(bet);
                        selectedGame.play(currentPlayer);
                        userManager.saveUser(currentPlayer);
                        System.out.println("[$] Balance: " + currentPlayer.getBalance());
                    }
                } catch (NumberFormatException e) {
                    System.out.println("[!] Invalid input. Please enter a valid number.");
                }
            }

            if (currentPlayer.getBalance() <= 0) {
                System.out.println("[!] Warning: You have run out of coins!");
                userManager.saveUser(currentPlayer);
            }
        }

        scanner.close();
    }
}

class UserManager {
    private String filename;
    private Map<String, String> passwords = new HashMap<>();
    private Map<String, Integer> balances = new HashMap<>();

    public UserManager(String filename) {
        this.filename = filename;
        loadUsers();
    }

    private void loadUsers() {
        File file = new File(filename);
        if (!file.exists())
            return;

        try (Scanner fileScanner = new Scanner(file)) {
            while (fileScanner.hasNextLine()) {
                String line = fileScanner.nextLine();
                String[] parts = line.split(",");
                if (parts.length == 3) {
                    passwords.put(parts[0], parts[1]);
                    balances.put(parts[0], Integer.parseInt(parts[2]));
                }
            }
        } catch (FileNotFoundException e) {
            System.out.println("[!] Could not load user data.");
        }
    }

    public boolean register(String username, String password) {
        if (passwords.containsKey(username))
            return false;
        passwords.put(username, password);
        balances.put(username, 1000); // Starting balance
        saveAll();
        return true;
    }

    public Player login(String username, String password) {
        if (passwords.containsKey(username) && passwords.get(username).equals(password)) {
            return new Player(username, balances.get(username));
        }
        return null;
    }

    public void saveUser(Player player) {
        balances.put(player.getName(), player.getBalance());
        saveAll();
    }

    private void saveAll() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filename))) {
            for (String username : passwords.keySet()) {
                writer.println(username + "," + passwords.get(username) + "," + balances.get(username));
            }
        } catch (IOException e) {
            System.out.println("[!] Could not save user data.");
        }
    }
}

class Player {
    private String name;
    private int balance;

    public Player(String name, int initialBalance) {
        this.name = name;
        this.balance = initialBalance;
    }

    public String getName() {
        return name;
    }

    public int getBalance() {
        return balance;
    }

    public void addBalance(int amount) {
        if (amount > 0) {
            this.balance += amount;
        }
    }

    public void deductBalance(int amount) {
        if (amount > 0 && amount <= this.balance) {
            this.balance -= amount;
        }
    }
}

interface Playable {
    void startGame();
}

abstract class Game {
    protected int betAmount;

    public boolean validateBet(int amount, Player player) {
        if (amount <= 0) {
            System.out.println("⚠️ Bet amount must be greater than 0.");
            return false;
        }
        if (amount > player.getBalance()) {
            System.out.println("⚠️ Insufficient balance for this bet!");
            return false;
        }
        return true;
    }

    public abstract void play(Player player);
}

class SlotMachine extends Game implements Playable {
    private static final String[] SYMBOLS = { "[@]", "[#]", "[7]", "[*]", "[$]" };
    private Random random = new Random();

    @Override
    public void startGame() {
        System.out.println("$$$ Welcome to the Ultimate Slot Machine! $$$");
    }

    @Override
    public void play(Player player) {
        System.out.print(">>> Spinning");
        try {
            for (int i = 0; i < 3; i++) {
                Thread.sleep(400);
                System.out.print(".");
            }
            System.out.println("\n");

            String[][] grid = new String[3][3];
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3; j++) {
                    grid[i][j] = SYMBOLS[random.nextInt(SYMBOLS.length)];
                }
            }

            // Display grid with animation
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3; j++) {
                    System.out.print(grid[i][j] + (j < 2 ? " | " : ""));
                    Thread.sleep(200);
                }
                System.out.println();
                if (i < 2) {
                    System.out.println("---------------");
                }
                Thread.sleep(300);
            }
            System.out.println();

            int totalWin = 0;
            int linesWon = 0;

            // Check Horizontal Rows
            for (int i = 0; i < 3; i++) {
                if (grid[i][0].equals(grid[i][1]) && grid[i][1].equals(grid[i][2])) {
                    totalWin += betAmount * 5;
                    linesWon++;
                    System.out.println("[✓] Row " + (i + 1) + " Match!");
                }
            }

            // Check Vertical Columns
            for (int j = 0; j < 3; j++) {
                if (grid[0][j].equals(grid[1][j]) && grid[1][j].equals(grid[2][j])) {
                    totalWin += betAmount * 5;
                    linesWon++;
                    System.out.println("[✓] Column " + (j + 1) + " Match!");
                }
            }

            // Check Diagonals
            if (grid[0][0].equals(grid[1][1]) && grid[1][1].equals(grid[2][2])) {
                totalWin += betAmount * 10;
                linesWon++;
                System.out.println("[✓] Diagonal Match (Top-Left to Bottom-Right)!");
            }
            if (grid[0][2].equals(grid[1][1]) && grid[1][1].equals(grid[2][0])) {
                totalWin += betAmount * 10;
                linesWon++;
                System.out.println("[✓] Diagonal Match (Top-Right to Bottom-Left)!");
            }

            if (linesWon > 0) {
                System.out.println(
                        "\n*** CONGRATULATIONS! You won " + totalWin + " coins across " + linesWon + " line(s)! ***");
                player.addBalance(totalWin);
            } else {
                System.out.println("--- LOSS! No matching lines. Better luck next time! ---");
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("\n[!] Spin interrupted.");
        }
    }
}

class Roulette extends Game implements Playable {
    private Random random = new Random();

    @Override
    public void startGame() {
        System.out.println("\n--- WELCOME TO ROULETTE ---");
        System.out.println("Bet on: RED (2x), BLACK (2x), or GREEN (14x)");
    }

    @Override
    public void play(Player player) {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Enter your bet color (RED/BLACK/GREEN): ");
        String chosenColor = scanner.nextLine().toUpperCase();

        if (!chosenColor.equals("RED") && !chosenColor.equals("BLACK") && !chosenColor.equals("GREEN")) {
            System.out.println("[!] Invalid color choice. Bet refunded.");
            player.addBalance(betAmount);
            return;
        }

        System.out.print(">>> Spinning Roulette Wheel");
        try {
            for (int i = 0; i < 3; i++) {
                Thread.sleep(500);
                System.out.print(".");
            }
            System.out.println();

            int result = random.nextInt(37); // 0-36
            String winningColor;
            if (result == 0)
                winningColor = "GREEN";
            else if (result <= 18)
                winningColor = "RED";
            else
                winningColor = "BLACK";

            System.out.println("Result: " + result + " (" + winningColor + ")");

            if (chosenColor.equals(winningColor)) {
                int multiplier = winningColor.equals("GREEN") ? 14 : 2;
                int winAmount = betAmount * multiplier;
                System.out.println("*** WIN! You earned " + winAmount + " coins! ***");
                player.addBalance(winAmount);
            } else {
                System.out.println("--- LOSS! Better luck next time. ---");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

class CoinFlip extends Game implements Playable {
    private Random random = new Random();

    @Override
    public void startGame() {
        System.out.println("\n--- WELCOME TO COIN FLIP ---");
        System.out.println("Guess: HEADS (H) or TAILS (T)");
    }

    @Override
    public void play(Player player) {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Choose Heads or Tails (H/T): ");
        String choice = scanner.nextLine().toUpperCase();

        if (!choice.equals("H") && !choice.equals("T")) {
            System.out.println("[!] Invalid choice. Bet refunded.");
            player.addBalance(betAmount);
            return;
        }

        System.out.print(">>> Flipping Coin");
        try {
            for (int i = 0; i < 3; i++) {
                Thread.sleep(400);
                System.out.print(".");
            }
            System.out.println();

            boolean isHeads = random.nextBoolean();
            String result = isHeads ? "H" : "T";
            String resultFull = isHeads ? "HEADS" : "TAILS";

            System.out.println("Result: " + resultFull);

            if (choice.equals(result)) {
                int winAmount = betAmount * 2;
                System.out.println("*** WIN! You doubled your bet! (+" + winAmount + " coins) ***");
                player.addBalance(winAmount);
            } else {
                System.out.println("--- LOSS! Better luck next time. ---");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
