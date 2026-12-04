<?php
include 'db.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $id = $_POST['id'] ?? '';

    if (empty($id)) {
        echo json_encode(array("status" => "error", "message" => "Route ID is required!"));
        exit();
    }

    $id = intval($id);
    $sql = "DELETE FROM regular_routes WHERE id = $id";

    if ($conn->query($sql) === TRUE) {
        echo json_encode(array("status" => "success", "message" => "Route deleted successfully!"));
    } else {
        echo json_encode(array("status" => "error", "message" => "Failed to delete: " . $conn->error));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request!"));
}

$conn->close();
?>