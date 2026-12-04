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
    $sql = "SELECT id, sport_name, sport_date, sport_time, stadium FROM sports_schedules WHERE phone = '$phone' ORDER BY id DESC";
    $result = $conn->query($sql);

    $todayTimestamp = strtotime(date("Y-m-d")); // আজকের তারিখ (রাত ১২টা)
    $activeSports = array();

    if ($result && $result->num_rows > 0) {
        while ($row = $result->fetch_assoc()) {
            $sportDateTimestamp = strtotime($row['sport_date']);

            // যদি খেলার তারিখ আজকের তারিখের চেয়ে পুরোনো হয়, তবে ডাটাবেজ থেকে ডিলিট করে দেওয়া
            if ($sportDateTimestamp !== false && $sportDateTimestamp < $todayTimestamp) {
                $expiredId = intval($row['id']);
                $conn->query("DELETE FROM sports_schedules WHERE id = $expiredId");
            } else {
                $activeSports[] = $row;
            }
        }
    }

    if (count($activeSports) > 0) {
        echo json_encode(array("status" => "success", "data" => $activeSports));
    } else {
        echo json_encode(array("status" => "empty", "message" => "No scheduled sports found."));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request!"));
}

$conn->close();
?>