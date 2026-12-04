<?php
include 'db.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $my_phone = $_POST['my_phone'] ?? '';
    $sport_name = $_POST['sport_name'] ?? '';
    $sport_date = $_POST['sport_date'] ?? '';
    $sport_time = $_POST['sport_time'] ?? '';
    $stadium = $_POST['stadium'] ?? '';

    if (empty($sport_name) || empty($sport_date)) {
        echo json_encode(array("status" => "error", "message" => "Sport name and date are required!"));
        exit();
    }

    $my_phone = $conn->real_escape_string($my_phone);
    $sport_name = $conn->real_escape_string($sport_name);
    $sport_date = $conn->real_escape_string($sport_date);
    $sport_time = $conn->real_escape_string($sport_time);
    $stadium = $conn->real_escape_string($stadium);

    // ২টি বাধ্যতামূলক (sport_name ও sport_date) মিলিয়ে বাকি ২টির জন্য স্কোরিং কুয়েরি
    $sql = "SELECT 
                s.id, s.sport_name, s.sport_date, s.sport_time, s.stadium,
                u.first_name, u.last_name, u.phone, u.blood_group,
                (
                    2 
                    + (CASE WHEN '$sport_time' != '' AND LOWER(TRIM(s.sport_time)) = LOWER(TRIM('$sport_time')) THEN 1 ELSE 0 END)
                    + (CASE WHEN '$stadium' != '' AND s.stadium != '' AND (LOWER(s.stadium) LIKE LOWER('%$stadium%') OR LOWER('$stadium') LIKE CONCAT('%', LOWER(s.stadium), '%')) THEN 1 ELSE 0 END)
                ) AS match_score
            FROM sports_schedules s
            INNER JOIN users u ON s.phone = u.phone
            WHERE LOWER(TRIM(s.sport_name)) = LOWER(TRIM('$sport_name'))
              AND TRIM(s.sport_date) = TRIM('$sport_date')
              AND s.phone != '$my_phone'
            ORDER BY match_score DESC, s.id DESC";

    $result = $conn->query($sql);

    if ($result && $result->num_rows > 0) {
        $partners = array();
        while ($row = $result->fetch_assoc()) {
            $partners[] = $row;
        }
        echo json_encode(array("status" => "success", "data" => $partners));
    } else {
        echo json_encode(array("status" => "empty", "message" => "No matching sports partner found for this sport & date!"));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request!"));
}

$conn->close();
?>