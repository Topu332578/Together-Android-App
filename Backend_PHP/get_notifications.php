<?php
include 'db.php';

$my_phone = isset($_POST['my_phone']) ? $conn->real_escape_string($_POST['my_phone']) : '';

// ইউজার নোটিফিকেশন পেজ ওপেন করলে সব unread নোটিফিকেশন read (1) হয়ে যাবে
$conn->query("UPDATE notifications SET is_read = 1 WHERE user_phone = '$my_phone' AND is_read = 0");

$sql = "SELECT * FROM notifications WHERE user_phone = '$my_phone' ORDER BY id DESC";
$result = $conn->query($sql);

$notifs = array();
if ($result && $result->num_rows > 0) {
    while ($row = $result->fetch_assoc()) {
        $notifs[] = $row;
    }
}

header('Content-Type: application/json');
echo json_encode($notifs);
$conn->close();
?>