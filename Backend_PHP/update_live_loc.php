<?php
include 'db.php';
date_default_timezone_set('Asia/Dhaka');

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $phone = $_POST['phone'] ?? '';
    $lat = $_POST['latitude'] ?? '0';
    $lng = $_POST['longitude'] ?? '0';
    $is_sharing = $_POST['is_sharing'] ?? '1'; // 1 = চালু, 0 = বন্ধ

    if (empty($phone)) {
        echo json_encode(array("status" => "error", "message" => "Phone required!"));
        exit();
    }

    $phone = $conn->real_escape_string($phone);
    $lat = floatval($lat);
    $lng = floatval($lng);
    $is_sharing = intval($is_sharing);
    $now = date("d M Y, h:i:s A");

    $sql = "INSERT INTO live_locations (phone, latitude, longitude, is_sharing, updated_at)
            VALUES ('$phone', $lat, $lng, $is_sharing, '$now')
            ON DUPLICATE KEY UPDATE
            latitude = IF($is_sharing = 1, $lat, latitude),
            longitude = IF($is_sharing = 1, $lng, longitude),
            is_sharing = $is_sharing,
            updated_at = '$now'";

    if ($conn->query($sql) === TRUE) {
        echo json_encode(array("status" => "success"));
    } else {
        echo json_encode(array("status" => "error", "message" => $conn->error));
    }
}
$conn->close();
?>