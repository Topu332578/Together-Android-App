<?php
include 'db.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $phone = $_POST['phone'] ?? '';
    $sport_name = $_POST['sport_name'] ?? '';
    $sport_date = $_POST['sport_date'] ?? '';
    $sport_time = $_POST['sport_time'] ?? '';
    $stadium = $_POST['stadium'] ?? '';

    if (empty($phone) || empty($sport_name) || empty($sport_date) || empty($sport_time)) {
        echo json_encode(array("status" => "error", "message" => "Sport name, date and time are required!"));
        exit();
    }

    $phone = $conn->real_escape_string($phone);
    $sport_name = $conn->real_escape_string($sport_name);
    $sport_date = $conn->real_escape_string($sport_date);
    $sport_time = $conn->real_escape_string($sport_time);
    $stadium = $conn->real_escape_string($stadium);

    $sql = "INSERT INTO sports_schedules (phone, sport_name, sport_date, sport_time, stadium) 
            VALUES ('$phone', '$sport_name', '$sport_date', '$sport_time', '$stadium')";

    if ($conn->query($sql) === TRUE) {
        $uRes = $conn->query("SELECT first_name, last_name FROM users WHERE phone = '$phone' LIMIT 1");
        $myName = ($uRes && $uRow = $uRes->fetch_assoc()) ? trim($uRow['first_name'] . ' ' . $uRow['last_name']) : $phone;

        $matchSql = "SELECT DISTINCT s.phone, u.first_name, u.last_name 
                     FROM sports_schedules s 
                     JOIN users u ON u.phone = s.phone 
                     WHERE LOWER(TRIM(s.sport_name)) = LOWER(TRIM('$sport_name')) 
                       AND TRIM(s.sport_date) = TRIM('$sport_date') 
                       AND s.phone != '$phone'";
        $matchRes = $conn->query($matchSql);

        if ($matchRes && $matchRes->num_rows > 0) {
            while ($mRow = $matchRes->fetch_assoc()) {
                $otherPhone = $mRow['phone'];
                $otherName = trim($mRow['first_name'] . ' ' . $mRow['last_name']);

                $msgForFirst = $conn->real_escape_string("You found a Sports Partner! $myName also wants to play $sport_name on $sport_date ($sport_time).");
                $msgForCurrent = $conn->real_escape_string("Sports Match Found! $otherName also wants to play $sport_name on $sport_date.");

                $conn->query("INSERT INTO notifications (user_phone, partner_phone, partner_name, category, message) VALUES ('$otherPhone', '$phone', '$myName', 'Sports', '$msgForFirst')");
                $conn->query("INSERT INTO notifications (user_phone, partner_phone, partner_name, category, message) VALUES ('$phone', '$otherPhone', '$otherName', 'Sports', '$msgForCurrent')");
            }
        }

        echo json_encode(array("status" => "success", "message" => "Sport schedule saved successfully!"));
    } else {
        echo json_encode(array("status" => "error", "message" => "Database Error: " . $conn->error));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request!"));
}

$conn->close();
?>