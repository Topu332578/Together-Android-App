<?php
include 'db.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $phone = $_POST['phone'] ?? '';

    if (empty($phone)) {
        echo json_encode(array("status" => "error", "message" => "Phone number is required!"));
        exit();
    }

    $phone = $conn->real_escape_string($phone);
    $sql = "SELECT id, current_location, destination, travel_time, days FROM regular_routes WHERE phone = '$phone' ORDER BY id DESC";
    $result = $conn->query($sql);

    $routes = array();
    if ($result && $result->num_rows > 0) {
        while ($row = $result->fetch_assoc()) {
            $routes[] = $row;
        }
        echo json_encode(array("status" => "success", "data" => $routes));
    } else {
        echo json_encode(array("status" => "empty", "message" => "No regular routes set yet."));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request!"));
}

$conn->close();
?>