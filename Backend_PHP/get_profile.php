<?php
include 'db.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $phone = $_POST['phone'] ?? '';

    if (empty($phone)) {
        echo json_encode(array("status" => "error", "message" => "Phone number is required!"));
        exit();
    }

    $phone = $conn->real_escape_string($phone);
    
    $sqlUser = "SELECT first_name, last_name, phone, blood_group, student_id_image, nid_image FROM users WHERE phone = '$phone'";
    $resultUser = $conn->query($sqlUser);

    if ($resultUser && $resultUser->num_rows > 0) {
        $userData = $resultUser->fetch_assoc();
        echo json_encode(array("status" => "success", "data" => $userData));
    } else {
        echo json_encode(array("status" => "error", "message" => "User profile not found!"));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request!"));
}

$conn->close();
?>