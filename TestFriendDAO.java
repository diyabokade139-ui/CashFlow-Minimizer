
public class TestFriendDAO {

    public static void main(String[] args) {

        FriendDAO dao = new FriendDAO();

        dao.addFriend("Diya");
        dao.addFriend("Rahul");
        dao.addFriend("Priya");

        System.out.println("\nFriends in database:");

        for (String name : dao.getAllFriends()) {
            System.out.println(name);
        }
    }
}
