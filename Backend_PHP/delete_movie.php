<?php
include 'db.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $id = $_POST['id'] ?? '';

    if (empty($id)) {
        echo json_encode(array("status" => "error", "message" => "Schedule ID is required!"));
        exit();
    }

    $id = intval($id);
    $sql = "DELETE FROM movie_schedules WHERE id = $id";

    if ($conn->query($sql) === TRUE) {
        echo json_encode(array("status" => "success", "message" => "Movie schedule deleted successfully!"));
    } else {
        echo json_encode(array("status" => "error", "message" => "Failed to delete: " . $conn->error));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request!"));
}

$conn->close();
?>