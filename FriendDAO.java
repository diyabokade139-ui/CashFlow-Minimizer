

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FriendDAO {

    public void addFriend(String name) {

        String sql = "INSERT INTO friends(name) VALUES(?)";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, name);
            ps.executeUpdate();

            System.out.println("Friend added successfully!");

        } catch (SQLException e) {
            System.out.println("Error adding friend: " + e.getMessage());
        }
    }

    public List<String> getAllFriends() {

        List<String> friends = new ArrayList<>();

        String sql = "SELECT name FROM friends ORDER BY friend_id";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                friends.add(rs.getString("name"));
            }

        } catch (SQLException e) {
            System.out.println("Error retrieving friends: " + e.getMessage());
        }

        return friends;
    }
}
