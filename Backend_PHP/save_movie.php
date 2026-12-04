<?php
include 'db.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $phone = $_POST['phone'] ?? '';
    $movie_name = $_POST['movie_name'] ?? '';
    $movie_date = $_POST['movie_date'] ?? '';
    $movie_time = $_POST['movie_time'] ?? '';
    $cineplex = $_POST['cineplex'] ?? '';

    if (empty($phone) || empty($movie_name) || empty($movie_date) || empty($movie_time)) {
        echo json_encode(array("status" => "error", "message" => "Movie name, date and time are required!"));
        exit();
    }

    $phone = $conn->real_escape_string($phone);
    $movie_name = $conn->real_escape_string($movie_name);
    $movie_date = $conn->real_escape_string($movie_date);
    $movie_time = $conn->real_escape_string($movie_time);
    $cineplex = $conn->real_escape_string($cineplex);

    $sql = "INSERT INTO movie_schedules (phone, movie_name, movie_date, movie_time, cineplex) 
            VALUES ('$phone', '$movie_name', '$movie_date', '$movie_time', '$cineplex')";

    if ($conn->query($sql) === TRUE) {
        $uRes = $conn->query("SELECT first_name, last_name FROM users WHERE phone = '$phone' LIMIT 1");
        $myName = ($uRes && $uRow = $uRes->fetch_assoc()) ? trim($uRow['first_name'] . ' ' . $uRow['last_name']) : $phone;

        $matchSql = "SELECT DISTINCT m.phone, u.first_name, u.last_name 
                     FROM movie_schedules m 
                     JOIN users u ON u.phone = m.phone 
                     WHERE LOWER(TRIM(m.movie_name)) = LOWER(TRIM('$movie_name')) 
                       AND TRIM(m.movie_date) = TRIM('$movie_date') 
                       AND m.phone != '$phone'";
        $matchRes = $conn->query($matchSql);

        if ($matchRes && $matchRes->num_rows > 0) {
            while ($mRow = $matchRes->fetch_assoc()) {
                $otherPhone = $mRow['phone'];
                $otherName = trim($mRow['first_name'] . ' ' . $mRow['last_name']);

                $msgForFirst = $conn->real_escape_string("You found a Movie Partner! $myName also wants to watch '$movie_name' on $movie_date ($movie_time).");
                $msgForCurrent = $conn->real_escape_string("Movie Match Found! $otherName also wants to watch '$movie_name' on $movie_date.");

                $conn->query("INSERT INTO notifications (user_phone, partner_phone, partner_name, category, message) VALUES ('$otherPhone', '$phone', '$myName', 'Movie', '$msgForFirst')");
                $conn->query("INSERT INTO notifications (user_phone, partner_phone, partner_name, category, message) VALUES ('$phone', '$otherPhone', '$otherName', 'Movie', '$msgForCurrent')");
            }
        }

        echo json_encode(array("status" => "success", "message" => "Movie schedule saved successfully!"));
    } else {
        echo json_encode(array("status" => "error", "message" => "Database Error: " . $conn->error));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request!"));
}

$conn->close();
?>