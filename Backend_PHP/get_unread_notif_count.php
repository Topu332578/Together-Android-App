<?php
include 'db.php';

$my_phone = isset($_POST['my_phone']) ? $conn->real_escape_string($_POST['my_phone']) : '';

$sql = "SELECT COUNT(*) AS unread_count FROM notifications WHERE user_phone = '$my_phone' AND is_read = 0";
$result = $conn->query($sql);

$count = 0;
if ($result && $row = $result->fetch_assoc()) {
    $count = $row['unread_count'];
}

echo $count;
$conn->close();
?>