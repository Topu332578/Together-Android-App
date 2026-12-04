<?php
include 'db.php';

$sender = isset($_POST['sender_phone']) ? $conn->real_escape_string($_POST['sender_phone']) : '';
$receiver = isset($_POST['receiver_phone']) ? $conn->real_escape_string($_POST['receiver_phone']) : '';
$message = isset($_POST['message']) ? $conn->real_escape_string($_POST['message']) : '';

if ($sender != '' && $receiver != '' && $message != '') {
    $sql = "INSERT INTO messages (sender_phone, receiver_phone, message) VALUES ('$sender', '$receiver', '$message')";
    if ($conn->query($sql) === TRUE) {
        echo "success";
    } else {
        echo "error";
    }
}
$conn->close();
?>