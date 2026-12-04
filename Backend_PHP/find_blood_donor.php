<?php
include 'db.php';
date_default_timezone_set('Asia/Dhaka');

// District বা Area-এর বানান ভুল থাকলেও মিল আছে কি না তা যাচাই করার ফাংশন
function isLocationMatch($searchLoc, $dbLoc) {
    $s1 = strtolower(trim(preg_replace('/[^a-zA-Z0-9\s]/', '', $searchLoc)));
    $s2 = strtolower(trim(preg_replace('/[^a-zA-Z0-9\s]/', '', $dbLoc)));

    if (empty($s1) || empty($s2)) {
        return false;
    }

    // ১. সরাসরি বা আংশিক মিল (যেমন: "Mirpur" এবং "Mirpur 10")
    if ($s1 === $s2 || strpos($s2, $s1) !== false || strpos($s1, $s2) !== false) {
        return true;
    }

    // ২. ধ্বনিগত মিল / Soundex (যেমন: "Dhaka" vs "Daka", "Gazipur" vs "Gajipur")
    if (soundex($s1) === soundex($s2)) {
        return true;
    }

    // ৩. বানানের সামান্য ভুল / Levenshtein Distance (যেমন: "Uttara" vs "Utara", "Gazipur" vs "Gaipur")
    $distance = levenshtein($s1, $s2);
    $maxLen = max(strlen($s1), strlen($s2));
    if ($maxLen >= 4 && $distance <= 2) {
        return true;
    }

    // ৪. শতকরা মিল (৭৫% বা তার বেশি মিললে)
    similar_text($s1, $s2, $percent);
    if ($percent >= 75) {
        return true;
    }

    return false;
}

// শেষ রক্তদানের তারিখ থেকে ৯০ দিন পার হয়েছে কি না তা যাচাই করা
function checkEligibility($lastDonation) {
    if (empty($lastDonation) || strcasecmp(trim($lastDonation), 'Never Donated') === 0) {
        return array("eligible" => true, "status_text" => "Eligible Now");
    }

    $donationTime = strtotime($lastDonation);
    if ($donationTime === false) {
        return array("eligible" => true, "status_text" => "Eligible Now");
    }

    $todayTime = strtotime(date("Y-m-d"));
    $daysPassed = floor(($todayTime - $donationTime) / (60 * 60 * 24));

    if ($daysPassed >= 90) {
        return array("eligible" => true, "status_text" => "Eligible Now");
    } else {
        $daysLeft = 90 - $daysPassed;
        return array("eligible" => false, "status_text" => "Wait " . $daysLeft . "d");
    }
}

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $my_phone = $_POST['my_phone'] ?? '';
    $blood_group = $_POST['blood_group'] ?? '';
    $district = $_POST['district'] ?? '';
    $area = $_POST['area'] ?? '';

    if (empty($blood_group)) {
        echo json_encode(array("status" => "error", "message" => "Blood group is required!"));
        exit();
    }

    $my_phone = $conn->real_escape_string($my_phone);
    $blood_group = $conn->real_escape_string($blood_group);

    // নির্দিষ্ট ব্লাড গ্রুপের অন্য সব ডোনার নিয়ে আসা
    $sql = "SELECT id, phone, donor_name, blood_group, district, area, last_donation_date 
            FROM blood_donors 
            WHERE UPPER(TRIM(blood_group)) = UPPER(TRIM('$blood_group'))
              AND phone != '$my_phone'";

    $result = $conn->query($sql);
    $donors = array();

    if ($result && $result->num_rows > 0) {
        while ($row = $result->fetch_assoc()) {
            $score = 1; // Blood Group মিলেছে (১ পয়েন্ট)

            // District মিললে +1 পয়েন্ট
            if (!empty($district) && isLocationMatch($district, $row['district'])) {
                $score += 1;
            }

            // Area মিললে +1 পয়েন্ট
            if (!empty($area) && isLocationMatch($area, $row['area'])) {
                $score += 1;
            }

            $eligibility = checkEligibility($row['last_donation_date']);
            $row['match_score'] = $score;
            $row['is_eligible'] = $eligibility['eligible'];
            $row['eligibility_text'] = $eligibility['status_text'];

            $donors[] = $row;
        }
    }

    if (count($donors) > 0) {
        // match_score অনুযায়ী বড় থেকে ছোট (3/3 -> 2/3 -> 1/3) এবং Eligible ডোনারদের অগ্রাধিকার দিয়ে সাজানো
        usort($donors, function ($a, $b) {
            if ($b['match_score'] !== $a['match_score']) {
                return $b['match_score'] - $a['match_score'];
            }
            if ($b['is_eligible'] !== $a['is_eligible']) {
                return $b['is_eligible'] ? 1 : -1;
            }
            return $b['id'] - $a['id'];
        });

        echo json_encode(array("status" => "success", "data" => $donors));
    } else {
        echo json_encode(array("status" => "empty", "message" => "No blood donor found for " . $blood_group . "!"));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request!"));
}

$conn->close();
?>