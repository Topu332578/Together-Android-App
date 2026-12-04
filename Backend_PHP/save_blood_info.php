<?php
include 'db.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $phone = $_POST['phone'] ?? '';
    $donor_name = $_POST['donor_name'] ?? '';
    $blood_group = $_POST['blood_group'] ?? '';
    $district = $_POST['district'] ?? '';
    $area = $_POST['area'] ?? '';
    $last_donation_date = $_POST['last_donation_date'] ?? 'Never Donated';

    if (empty($phone) || empty($donor_name) || empty($blood_group) || empty($district) || empty($area)) {
        echo json_encode(array("status" => "error", "message" => "Name, Blood Group, District and Area are required!"));
        exit();
    }

    $phone = $conn->real_escape_string($phone);
    $donor_name = $conn->real_escape_string($donor_name);
    $blood_group = $conn->real_escape_string($blood_group);
    $district = $conn->real_escape_string($district);
    $area = $conn->real_escape_string($area);
    $last_donation_date = $conn->real_escape_string($last_donation_date);

    $sql = "INSERT INTO blood_donors (phone, donor_name, blood_group, district, area, last_donation_date) 
            VALUES ('$phone', '$donor_name', '$blood_group', '$district', '$area', '$last_donation_date')
            ON DUPLICATE KEY UPDATE 
            donor_name = '$donor_name', 
            blood_group = '$blood_group', 
            district = '$district', 
            area = '$area', 
            last_donation_date = '$last_donation_date'";

    if ($conn->query($sql) === TRUE) {
        $matchSql = "SELECT DISTINCT phone, donor_name 
                     FROM blood_donors 
                     WHERE UPPER(TRIM(blood_group)) = UPPER(TRIM('$blood_group')) 
                       AND LOWER(TRIM(district)) = LOWER(TRIM('$district')) 
                       AND phone != '$phone'";
        $matchRes = $conn->query($matchSql);

        if ($matchRes && $matchRes->num_rows > 0) {
            while ($mRow = $matchRes->fetch_assoc()) {
                $otherPhone = $mRow['phone'];
                $otherName = $mRow['donor_name'];

                $msgForFirst = $conn->real_escape_string("Blood Group Match! $donor_name ($blood_group) is also registered in $area, $district.");
                $msgForCurrent = $conn->real_escape_string("Blood Group Match! $otherName ($blood_group) is also available in {$mRow['area']}, $district.");

                $conn->query("INSERT INTO notifications (user_phone, partner_phone, partner_name, category, message) VALUES ('$otherPhone', '$phone', '$donor_name', 'Blood', '$msgForFirst')");
                $conn->query("INSERT INTO notifications (user_phone, partner_phone, partner_name, category, message) VALUES ('$phone', '$otherPhone', '$otherName', 'Blood', '$msgForCurrent')");
            }
        }

        echo json_encode(array("status" => "success", "message" => "Blood donor info saved successfully!"));
    } else {
        echo json_encode(array("status" => "error", "message" => "Database Error: " . $conn->error));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request!"));
}

$conn->close();
?>