<?php
include 'db.php';

$user1 = isset($_POST['user1']) ? $conn->real_escape_string($_POST['user1']) : '';
$user2 = isset($_POST['user2']) ? $conn->real_escape_string($_POST['user2']) : '';

// user1 (বর্তমান ইউজার) চ্যাট ওপেন করলে user2-এর পাঠানো সব মেসেজ read (1) হয়ে যাবে
$conn->query("UPDATE messages SET is_read = 1 WHERE sender_phone = '$user2' AND receiver_phone = '$user1' AND is_read = 0");

$sql = "SELECT * FROM messages 
        WHERE (sender_phone = '$user1' AND receiver_phone = '$user2') 
           OR (sender_phone = '$user2' AND receiver_phone = '$user1') 
        ORDER BY id ASC";

$result = $conn->query($sql);
$messages = array();

if ($result && $result->num_rows > 0) {
    while ($row = $result->fetch_assoc()) {
        $messages[] = $row;
    }
}

header('Content-Type: application/json');
echo json_encode($messages);
$conn->close();
?>