<?php
include 'db.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $phone = $_POST['phone'] ?? '';

    if (empty($phone)) {
        echo json_encode(array("status" => "error", "message" => "Phone number is required!"));
        exit();
    }

    $phone = $conn->real_escape_string($phone);
    $sql = "SELECT id, donor_name, blood_group, district, area, last_donation_date FROM blood_donors WHERE phone = '$phone'";
    $result = $conn->query($sql);

    if ($result && $result->num_rows > 0) {
        $row = $result->fetch_assoc();
        echo json_encode(array("status" => "success", "data" => $row));
    } else {
        echo json_encode(array("status" => "empty", "message" => "No blood donor info set yet."));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request!"));
}

$conn->close();
?>