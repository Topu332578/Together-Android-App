<?php
include 'db.php';

$my_phone = isset($_POST['my_phone']) ? $conn->real_escape_string($_POST['my_phone']) : '';

$sql = "SELECT m.sender_phone, m.receiver_phone, m.message, m.created_at, m.is_read, u.first_name, u.last_name 
        FROM messages m
        JOIN users u ON u.phone = IF(m.sender_phone = '$my_phone', m.receiver_phone, m.sender_phone)
        WHERE m.id IN (
            SELECT MAX(id) 
            FROM messages 
            WHERE sender_phone = '$my_phone' OR receiver_phone = '$my_phone'
            GROUP BY IF(sender_phone = '$my_phone', receiver_phone, sender_phone)
        )
        ORDER BY m.id DESC";

$result = $conn->query($sql);
$inbox = array();

if ($result && $result->num_rows > 0) {
    while ($row = $result->fetch_assoc()) {
        $other_phone = ($row['sender_phone'] == $my_phone) ? $row['receiver_phone'] : $row['sender_phone'];
        $is_unread = ($row['receiver_phone'] == $my_phone && $row['is_read'] == 0) ? 1 : 0;
        $inbox[] = array(
            'partner_phone' => $other_phone,
            'partner_name' => trim($row['first_name'] . ' ' . $row['last_name']),
            'last_message' => $row['message'],
            'time' => $row['created_at'],
            'is_unread' => $is_unread
        );
    }
}

header('Content-Type: application/json');
echo json_encode($inbox);
$conn->close();
?>