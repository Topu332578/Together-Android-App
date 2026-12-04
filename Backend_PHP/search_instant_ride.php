<?php
header('Content-Type: application/json');
include 'db.php';

$phone = $_POST['phone'] ?? '';
$current_address = $_POST['current_address'] ?? '';
$lat = floatval($_POST['latitude'] ?? 0);
$lng = floatval($_POST['longitude'] ?? 0);
$destination = trim($_POST['destination'] ?? '');

if (empty($phone) || empty($destination) || ($lat == 0 && $lng == 0)) {
    echo json_encode(array("status" => "error", "message" => "Invalid location or destination"));
    exit();
}

$phoneSafe = $conn->real_escape_string($phone);
$addrSafe = $conn->real_escape_string($current_address);
$destSafe = $conn->real_escape_string($destination);

// ১. বর্তমান ইউজারের সার্চ রিকোয়েস্ট সেভ বা আপডেট করা
$upsertSql = "INSERT INTO instant_rides (phone, current_address, latitude, longitude, destination, updated_at)
              VALUES ('$phoneSafe', '$addrSafe', $lat, $lng, '$destSafe', NOW())
              ON DUPLICATE KEY UPDATE
              current_address = '$addrSafe',
              latitude = $lat,
              longitude = $lng,
              destination = '$destSafe',
              updated_at = NOW()";
$conn->query($upsertSql);

// বানান ভুল হলেও গন্তব্য ম্যাচ করার ফাংশন (যেমন: dhanmondi/danmondi, uttara/uttala, daffodil varsity/dafodel versiti)
function isDestinationMatch($dest1, $dest2) {
    $d1 = strtolower(trim(preg_replace('/\s+/', ' ', $dest1)));
    $d2 = strtolower(trim(preg_replace('/\s+/', ' ', $dest2)));

    if ($d1 === $d2) return true;

    // পুরো বাক্যের বানান ৭২% বা তার বেশি মিলে গেলে (যেমন uttara vs uttala)
    similar_text($d1, $d2, $percent);
    if ($percent >= 72) return true;

    // শব্দ ভেঙে প্রতিটি শব্দের উচ্চারণ (metaphone) ও বানান যাচাই (যেমন daffodil varsity vs dafodel versiti)
    $words1 = explode(' ', $d1);
    $words2 = explode(' ', $d2);

    if (count($words1) === count($words2)) {
        $matchedWords = 0;
        for ($i = 0; $i < count($words1); $i++) {
            $w1 = $words1[$i];
            $w2 = $words2[$i];
            similar_text($w1, $w2, $wPercent);
            if ($w1 === $w2 || metaphone($w1) === metaphone($w2) || $wPercent >= 70) {
                $matchedWords++;
            }
        }
        if ($matchedWords === count($words1)) return true;
    }

    return false;
}

// ২. ১০০ মিটার (100 meters) এলাকার মধ্যে থাকা সক্রিয় রাইডার আনা (গত ৫ মিনিটের মধ্যে)
$searchSql = "SELECT u.first_name, u.last_name, u.phone, u.blood_group,
                     r.destination, r.updated_at,
                     (6371000 * acos(
                         cos(radians($lat)) * cos(radians(r.latitude)) *
                         cos(radians(r.longitude) - radians($lng)) +
                         sin(radians($lat)) * sin(radians(r.latitude))
                     )) AS distance_meters
              FROM instant_rides r
              JOIN users u ON r.phone = u.phone
              WHERE r.phone != '$phoneSafe'
                AND r.updated_at >= NOW() - INTERVAL 5 MINUTE
              HAVING distance_meters <= 100
              ORDER BY distance_meters ASC";

$result = $conn->query($searchSql);
$matches = array();

if ($result && $result->num_rows > 0) {
    while ($row = $result->fetch_assoc()) {
        if (isDestinationMatch($destination, $row['destination'])) {
            $row['distance_meters'] = round(floatval($row['distance_meters']));
            $matches[] = $row;
        }
    }
}

echo json_encode(array(
    "status" => "success",
    "matches" => $matches
));

$conn->close();
?>