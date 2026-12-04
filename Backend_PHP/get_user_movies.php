<?php
include 'db.php';
date_default_timezone_set('Asia/Dhaka');

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $phone = $_POST['phone'] ?? '';

    if (empty($phone)) {
        echo json_encode(array("status" => "error", "message" => "Phone number is required!"));
        exit();
    }

    $phone = $conn->real_escape_string($phone);
    $sql = "SELECT id, movie_name, movie_date, movie_time, cineplex FROM movie_schedules WHERE phone = '$phone' ORDER BY id DESC";
    $result = $conn->query($sql);

    $todayTimestamp = strtotime(date("Y-m-d"));
    $activeMovies = array();

    if ($result && $result->num_rows > 0) {
        while ($row = $result->fetch_assoc()) {
            $movieDateTimestamp = strtotime($row['movie_date']);

            // তারিখ পার হয়ে গেলে অটোমেটিক ডাটাবেজ থেকে মুছে ফেলা
            if ($movieDateTimestamp !== false && $movieDateTimestamp < $todayTimestamp) {
                $expiredId = intval($row['id']);
                $conn->query("DELETE FROM movie_schedules WHERE id = $expiredId");
            } else {
                $activeMovies[] = $row;
            }
        }
    }

    if (count($activeMovies) > 0) {
        echo json_encode(array("status" => "success", "data" => $activeMovies));
    } else {
        echo json_encode(array("status" => "empty", "message" => "No scheduled movies found."));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request!"));
}

$conn->close();
?>