<?php
include 'db.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $phone = $_POST['phone'] ?? '';
    $current_location = $_POST['current_location'] ?? '';
    $destination = $_POST['destination'] ?? '';
    $travel_time = $_POST['travel_time'] ?? '';
    $days = $_POST['days'] ?? '';

    if (empty($phone) || empty($current_location) || empty($destination) || empty($travel_time) || empty($days)) {
        echo json_encode(array("status" => "error", "message" => "All fields are required!"));
        exit();
    }

    $phone = $conn->real_escape_string($phone);
    $current_location = $conn->real_escape_string($current_location);
    $destination = $conn->real_escape_string($destination);
    $travel_time = $conn->real_escape_string($travel_time);
    $days = $conn->real_escape_string($days);

    $sql = "INSERT INTO regular_routes (phone, current_location, destination, travel_time, days) 
            VALUES ('$phone', '$current_location', '$destination', '$travel_time', '$days')";
    
    if ($conn->query($sql) === TRUE) {
        // বর্তমান ইউজারের নাম বের করা
        $uRes = $conn->query("SELECT first_name, last_name FROM users WHERE phone = '$phone' LIMIT 1");
        $myName = ($uRes && $uRow = $uRes->fetch_assoc()) ? trim($uRow['first_name'] . ' ' . $uRow['last_name']) : $phone;

        // একই রুট আগে থেকে অন্য কেউ সেভ করে রেখেছে কি না চেক করা
        $matchSql = "SELECT DISTINCT r.phone, u.first_name, u.last_name 
                     FROM regular_routes r 
                     JOIN users u ON u.phone = r.phone 
                     WHERE LOWER(TRIM(r.current_location)) = LOWER(TRIM('$current_location')) 
                       AND LOWER(TRIM(r.destination)) = LOWER(TRIM('$destination')) 
                       AND r.phone != '$phone'";
        $matchRes = $conn->query($matchSql);

        if ($matchRes && $matchRes->num_rows > 0) {
            while ($mRow = $matchRes->fetch_assoc()) {
                $otherPhone = $mRow['phone'];
                $otherName = trim($mRow['first_name'] . ' ' . $mRow['last_name']);

                $msgForFirst = $conn->real_escape_string("You found a Ride Partner! $myName is also traveling from $current_location to $destination ($travel_time, $days).");
                $msgForCurrent = $conn->real_escape_string("Ride Match Found! $otherName is also traveling from $current_location to $destination.");

                $conn->query("INSERT INTO notifications (user_phone, partner_phone, partner_name, category, message) VALUES ('$otherPhone', '$phone', '$myName', 'Ride', '$msgForFirst')");
                $conn->query("INSERT INTO notifications (user_phone, partner_phone, partner_name, category, message) VALUES ('$phone', '$otherPhone', '$otherName', 'Ride', '$msgForCurrent')");
            }
        }

        echo json_encode(array("status" => "success", "message" => "Route saved successfully!"));
    } else {
        echo json_encode(array("status" => "error", "message" => "Database Error: " . $conn->error));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request method!"));
}

$conn->close();
?>