import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

class Message {
    private String messageID;
    private String content;
    private LocalDateTime timestamp;
    private User sender;
    private boolean deleted;

    public Message(String content, String messageID, User sender) {
        this.content   = content;
        this.messageID = messageID;
        this.sender    = sender;
        this.timestamp = LocalDateTime.now();
        this.deleted   = false;
    }

    public void edit(String newContent) {
        if (!deleted) this.content = newContent;
    }

    public void delete() {
        this.deleted = true;
        this.content = "[This message was deleted]";
    }

    public void forward(Conversation target) {
        Message copy = new Message("[Forwarded] " + this.content,
                MessengerApp.nextMessageID(), this.sender);
        target.addMessage(copy);
    }

    public String  getMessageID() { return messageID; }
    public String  getContent()   { return content; }
    public User    getSender()    { return sender; }
    public boolean isDeleted()    { return deleted; }

    @Override
    public String toString() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm");
        return String.format("[%s, %s] %s", sender.getUsername(), timestamp.format(fmt), content);
    }
}

class Conversation {
    private String       chatID;
    private String       name;
    private List<User>    participants;
    private List<Message> messages;

    public Conversation(String chatID, String name) {
        this.chatID       = chatID;
        this.name         = name;
        this.participants = new ArrayList<>();
        this.messages     = new ArrayList<>();
    }

    public void addParticipant(User user) {
        if (!participants.contains(user)) participants.add(user);
    }

    public void removeParticipant(User user) {
        participants.remove(user);
    }

    public void viewParticipants() {
        System.out.println("Participants in \"" + name + "\":");
        for (User u : participants)
            System.out.printf("  - %s (ID: %d)%n", u.getUsername(), u.getUserID());
    }

    public void addMessage(Message msg) {
        messages.add(msg);
    }

    public List<Message>  getMessages()     { return messages; }
    public List<User>     getParticipants() { return participants; }
    public String         getChatID()       { return chatID; }
    public String         getName()         { return name; }

    @Override
    public String toString() {
        return String.format("\"%s\" (%d msg, %d participants)", name, messages.size(), participants.size());
    }
}

class User {
    private String             username;
    private String             email;
    private int                userID;
    private List<Conversation> conversations;

    public User(String username, String email, int userID) {
        this.username      = username;
        this.email         = email;
        this.userID        = userID;
        this.conversations = new ArrayList<>();
    }

    public void sendMessage(String content, Conversation conv) {
        if (!conversations.contains(conv)) {
            System.out.println("You are not a participant of this conversation.");
            return;
        }
        conv.addMessage(new Message(content, MessengerApp.nextMessageID(), this));
    }

    public void joinConversation(Conversation conv) {
        if (!conversations.contains(conv)) {
            conversations.add(conv);
            conv.addParticipant(this);
        }
    }

    public void leaveConversation(Conversation conv) {
        conversations.remove(conv);
        conv.removeParticipant(this);
    }

    public Conversation newConversation(String name) {
        Conversation conv = new Conversation(MessengerApp.nextConvID(), name);
        joinConversation(conv);
        MessengerApp.getInstance().registerConversation(conv);
        return conv;
    }

    public void whoAmI() {
        System.out.println("Username      : " + username);
        System.out.println("Email         : " + email);
        System.out.println("User ID       : " + userID);
        System.out.println("Conversations : " + conversations.size());
    }

    public String             getUsername()      { return username; }
    public String             getEmail()         { return email; }
    public int                getUserID()        { return userID; }
    public List<Conversation> getConversations() { return conversations; }
}

class MessengerApp {
    private static MessengerApp    instance;
    private        List<User>        users;
    private        List<Conversation> conversations;
    private        User              currentUser;

    private static int userCounter = 0;
    private static int msgCounter  = 0;
    private static int convCounter = 0;

    private MessengerApp() {
        users         = new ArrayList<>();
        conversations = new ArrayList<>();
    }

    public static MessengerApp getInstance() {
        if (instance == null) instance = new MessengerApp();
        return instance;
    }

    public static String nextMessageID() { return "msg-"  + (++msgCounter); }
    public static String nextConvID()    { return "conv-" + (++convCounter); }
    public static int    nextUserID()    { return ++userCounter; }

    /** Register a new user. Returns null if username is already taken. */
    public User register(String username, String email) {
        for (User u : users)
            if (u.getUsername().equalsIgnoreCase(username)) return null;
        User user = new User(username, email, nextUserID());
        users.add(user);
        return user;
    }

    /** Login by username. Returns null if not found. */
    public User login(String username) {
        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(username)) {
                currentUser = u;
                return u;
            }
        }
        return null;
    }

    public void logout() { currentUser = null; }

    public void registerConversation(Conversation conv) { conversations.add(conv); }

    public List<Conversation> getAllConversations() { return conversations; }
    public List<User>         getAllUsers()         { return users; }
    public User               getCurrentUser()      { return currentUser; }
}

public class Main {
    private static final Scanner      sc  = new Scanner(System.in);
    private static final MessengerApp app = MessengerApp.getInstance();

    public static void main(String[] args) {
        printBanner();
        boolean running = true;
        while (running) {
            running = (app.getCurrentUser() == null) ? authMenu() : mainMenu();
        }
        System.out.println("\nGoodbye!");
        sc.close();
    }

    private static void printBanner() {
        System.out.println("╔══════════════════════════════╗");
        System.out.println("║    Simple Messenger Clone    ║");
        System.out.println("╚══════════════════════════════╝");
    }

    private static boolean authMenu() {
        System.out.println("\n── Welcome ──");
        System.out.println("1. Register");
        System.out.println("2. Login");
        System.out.println("3. Exit");
        System.out.print("> ");
        switch (sc.nextLine().trim()) {
            case "1": registerFlow(); break;
            case "2": loginFlow();    break;
            case "3": return false;
            default:  System.out.println("Invalid option.");
        }
        return true;
    }

    private static void registerFlow() {
        System.out.print("Username : ");
        String username = sc.nextLine().trim();
        System.out.print("Email    : ");
        String email = sc.nextLine().trim();
        User user = app.register(username, email);
        if (user == null)
            System.out.println("Username already taken.");
        else
            System.out.printf("Registered! Welcome, %s (ID: %d).%n", user.getUsername(), user.getUserID());
    }

    private static void loginFlow() {
        System.out.print("Username: ");
        User user = app.login(sc.nextLine().trim());
        if (user == null)
            System.out.println("User not found.");
        else
            System.out.println("Logged in as " + user.getUsername() + ".");
    }

    private static boolean mainMenu() {
        User me = app.getCurrentUser();
        System.out.println("\n── Main Menu (" + me.getUsername() + ") ──");
        System.out.println("1. My conversations");
        System.out.println("2. New conversation");
        System.out.println("3. Browse all conversations");
        System.out.println("4. My profile");
        System.out.println("5. Logout");
        System.out.println("6. Exit");
        System.out.print("> ");
        switch (sc.nextLine().trim()) {
            case "1": viewMyConversations();            break;
            case "2": newConversationFlow();            break;
            case "3": browseConversations();            break;
            case "4": me.whoAmI();                      break;
            case "5": app.logout(); System.out.println("Logged out."); break;
            case "6": return false;
            default:  System.out.println("Invalid option.");
        }
        return true;
    }

    private static void viewMyConversations() {
        List<Conversation> convs = app.getCurrentUser().getConversations();
        if (convs.isEmpty()) { System.out.println("You have no conversations yet."); return; }
        System.out.println("\n── Your Conversations ──");
        for (int i = 0; i < convs.size(); i++)
            System.out.printf("[%d] %s%n", i + 1, convs.get(i));
        System.out.print("Enter number to open (0 to go back): ");
        int idx = readInt();
        if (idx < 1 || idx > convs.size()) return;
        conversationView(convs.get(idx - 1));
    }

    private static void browseConversations() {
        List<Conversation> all = app.getAllConversations();
        if (all.isEmpty()) { System.out.println("No conversations exist yet."); return; }
        System.out.println("\n── All Conversations ──");
        for (int i = 0; i < all.size(); i++)
            System.out.printf("[%d] %s%n", i + 1, all.get(i));
        System.out.print("Enter number to join & open (0 to go back): ");
        int idx = readInt();
        if (idx < 1 || idx > all.size()) return;
        Conversation conv = all.get(idx - 1);
        app.getCurrentUser().joinConversation(conv);
        System.out.println("Joined \"" + conv.getName() + "\".");
        conversationView(conv);
    }

    private static void newConversationFlow() {
        System.out.print("Conversation name: ");
        String name = sc.nextLine().trim();
        if (name.isEmpty()) { System.out.println("Name cannot be empty."); return; }
        Conversation conv = app.getCurrentUser().newConversation(name);
        System.out.printf("Created \"%s\" (%s).%n", conv.getName(), conv.getChatID());
        inviteParticipantsFlow(conv);
        conversationView(conv);
    }

    private static void inviteParticipantsFlow(Conversation conv) {
        User me = app.getCurrentUser();
        List<User> invitable = new ArrayList<>();
        for (User u : app.getAllUsers())
            if (!u.equals(me) && !conv.getParticipants().contains(u)) invitable.add(u);
        if (invitable.isEmpty()) return;
        System.out.println("Invite users — enter numbers separated by commas, or press Enter to skip:");
        for (int i = 0; i < invitable.size(); i++)
            System.out.printf("  [%d] %s%n", i + 1, invitable.get(i).getUsername());
        System.out.print("> ");
        String line = sc.nextLine().trim();
        if (line.isEmpty()) return;
        for (String part : line.split(",")) {
            try {
                int idx = Integer.parseInt(part.trim()) - 1;
                if (idx >= 0 && idx < invitable.size()) {
                    User invited = invitable.get(idx);
                    invited.joinConversation(conv);
                    System.out.println("Added " + invited.getUsername() + ".");
                }
            } catch (NumberFormatException ignored) {}
        }
    }

    private static void conversationView(Conversation conv) {
        while (true) {
            printMessages(conv);
            System.out.println("── " + conv.getName() + " ──");
            System.out.println("1. Send message       5. Add participant");
            System.out.println("2. Edit a message     6. View participants");
            System.out.println("3. Delete a message   7. Leave conversation");
            System.out.println("4. Forward a message  8. Back");
            System.out.print("> ");
            switch (sc.nextLine().trim()) {
                case "1": sendMessageFlow(conv);         break;
                case "2": editMessageFlow(conv);         break;
                case "3": deleteMessageFlow(conv);       break;
                case "4": forwardMessageFlow(conv);      break;
                case "5": inviteParticipantsFlow(conv);  break;
                case "6": conv.viewParticipants();       break;
                case "7":
                    app.getCurrentUser().leaveConversation(conv);
                    System.out.println("Left \"" + conv.getName() + "\".");
                    return;
                case "8": return;
                default:  System.out.println("Invalid option.");
            }
        }
    }

    private static void printMessages(Conversation conv) {
        List<Message> msgs = conv.getMessages();
        System.out.println("\n┌─ " + conv.getName() + " " + "─".repeat(Math.max(0, 30 - conv.getName().length())));
        if (msgs.isEmpty()) {
            System.out.println("│  (no messages yet)");
        } else {
            for (int i = 0; i < msgs.size(); i++)
                System.out.printf("│ [%d] %s%n", i + 1, msgs.get(i));
        }
        System.out.println("└" + "─".repeat(32));
    }

    private static void sendMessageFlow(Conversation conv) {
        System.out.print("Message: ");
        String content = sc.nextLine().trim();
        if (content.isEmpty()) { System.out.println("Cannot send an empty message."); return; }
        app.getCurrentUser().sendMessage(content, conv);
    }

    private static void editMessageFlow(Conversation conv) {
        List<Message> msgs = conv.getMessages();
        if (msgs.isEmpty()) { System.out.println("No messages to edit."); return; }
        System.out.print("Message number to edit: ");
        int idx = readInt() - 1;
        if (idx < 0 || idx >= msgs.size()) { System.out.println("Invalid number."); return; }
        Message msg = msgs.get(idx);
        if (!msg.getSender().equals(app.getCurrentUser())) {
            System.out.println("You can only edit your own messages."); return;
        }
        if (msg.isDeleted()) { System.out.println("Cannot edit a deleted message."); return; }
        System.out.print("New content: ");
        String newContent = sc.nextLine().trim();
        if (newContent.isEmpty()) { System.out.println("Content cannot be empty."); return; }
        msg.edit(newContent);
        System.out.println("Message edited.");
    }

    private static void deleteMessageFlow(Conversation conv) {
        List<Message> msgs = conv.getMessages();
        if (msgs.isEmpty()) { System.out.println("No messages to delete."); return; }
        System.out.print("Message number to delete: ");
        int idx = readInt() - 1;
        if (idx < 0 || idx >= msgs.size()) { System.out.println("Invalid number."); return; }
        Message msg = msgs.get(idx);
        if (!msg.getSender().equals(app.getCurrentUser())) {
            System.out.println("You can only delete your own messages."); return;
        }
        msg.delete();
        System.out.println("Message deleted.");
    }

    private static void forwardMessageFlow(Conversation conv) {
        List<Message> msgs = conv.getMessages();
        if (msgs.isEmpty()) { System.out.println("No messages to forward."); return; }
        System.out.print("Message number to forward: ");
        int idx = readInt() - 1;
        if (idx < 0 || idx >= msgs.size()) { System.out.println("Invalid number."); return; }
        Message msg = msgs.get(idx);
        if (msg.isDeleted()) { System.out.println("Cannot forward a deleted message."); return; }

        List<Conversation> targets = new ArrayList<>(app.getCurrentUser().getConversations());
        targets.remove(conv);
        if (targets.isEmpty()) { System.out.println("No other conversations to forward to."); return; }
        System.out.println("Forward to:");
        for (int i = 0; i < targets.size(); i++)
            System.out.printf("  [%d] %s%n", i + 1, targets.get(i).getName());
        System.out.print("> ");
        int ci = readInt() - 1;
        if (ci < 0 || ci >= targets.size()) { System.out.println("Invalid number."); return; }
        msg.forward(targets.get(ci));
        System.out.println("Message forwarded to \"" + targets.get(ci).getName() + "\".");
    }

    private static int readInt() {
        try { return Integer.parseInt(sc.nextLine().trim()); }
        catch (NumberFormatException e) { return -1; }
    }
}
