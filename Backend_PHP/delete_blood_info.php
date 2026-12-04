<?php
include 'db.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $id = $_POST['id'] ?? '';

    if (empty($id)) {
        echo json_encode(array("status" => "error", "message" => "Record ID is required!"));
        exit();
    }

    $id = intval($id);
    $sql = "DELETE FROM blood_donors WHERE id = $id";

    if ($conn->query($sql) === TRUE) {
        echo json_encode(array("status" => "success", "message" => "Blood donor info removed successfully!"));
    } else {
        echo json_encode(array("status" => "error", "message" => "Failed to delete: " . $conn->error));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request!"));
}

$conn->close();
?>