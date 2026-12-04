<?php
include 'db.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $phone = $_POST['phone'] ?? '';
    $password = $_POST['password'] ?? '';

    if (empty($phone) || empty($password)) {
        echo json_encode(array("status" => "error", "message" => "Please fill all fields!"));
        exit();
    }

    // ডাটাবেজ থেকে ফোন নম্বর ও পাসওয়ার্ড মিলিয়ে দেখা
    $sql = "SELECT * FROM users WHERE phone = '$phone' AND password = '$password'";
    $result = $conn->query($sql);

    if ($result->num_rows > 0) {
        echo json_encode(array("status" => "success", "message" => "Login Successful"));
    } else {
        echo json_encode(array("status" => "error", "message" => "Invalid Phone Number or Password!"));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request method!"));
}

$conn->close();
?>