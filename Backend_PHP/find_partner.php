<?php
include 'db.php';

// দুটি লোকেশনের মধ্যে বানান ভুল থাকলেও কতটুকু মিল আছে (0.0 থেকে 1.0) তা বের করার ফাংশন
function getLocationSimilarity($searchLoc, $dbLoc) {
    $s1 = strtolower(trim(preg_replace('/[^a-zA-Z0-9\s]/', '', $searchLoc)));
    $s2 = strtolower(trim(preg_replace('/[^a-zA-Z0-9\s]/', '', $dbLoc)));

    if (empty($s1) || empty($s2)) {
        return 0.0;
    }

    // ১. হুবহু মিলে গেলে ১০০% (1.0)
    if ($s1 === $s2) {
        return 1.0;
    }

    // ২. একটি আরেকটির ভেতরে থাকলে (যেমন: "Uttara" এবং "Uttara Metro")
    if (strpos($s2, $s1) !== false || strpos($s1, $s2) !== false) {
        return 0.92;
    }

    // ৩. শব্দভিত্তিক তুলনা (যেমন: "Uttara Metro" vs "Utola Metlo", "Asuloa" vs "Apulia")
    $words1 = array_values(array_filter(explode(' ', $s1)));
    $words2 = array_values(array_filter(explode(' ', $s2)));

    $totalScore = 0.0;
    foreach ($words1 as $w1) {
        $bestWordScore = 0.0;
        foreach ($words2 as $w2) {
            if ($w1 === $w2) {
                $score = 1.0;
            } elseif (soundex($w1) === soundex($w2)) {
                $score = 0.88;
            } else {
                $dist = levenshtein($w1, $w2);
                $maxLen = max(strlen($w1), strlen($w2));
                $levRatio = ($maxLen > 0) ? (1.0 - ($dist / $maxLen)) : 0.0;

                similar_text($w1, $w2, $simPercent);
                $simRatio = $simPercent / 100.0;

                $score = max($levRatio, $simRatio);
            }
            if ($score > $bestWordScore) {
                $bestWordScore = $score;
            }
        }
        $totalScore += $bestWordScore;
    }

    $avgScore = $totalScore / count($words1);

    // সামগ্রিক বাক্যের সাথেও তুলনা করে সর্বোচ্চটি নেওয়া
    similar_text($s1, $s2, $overallPercent);
    $overallRatio = $overallPercent / 100.0;

    return max($avgScore, $overallRatio);
}

// সময়ের পার্থক্য (মিনিটে) বের করার ফাংশন (যেমন: 09:00 AM এবং 08:45 AM -> 15 মিনিট)
function getTimeDifferenceMinutes($time1, $time2) {
    $t1 = strtotime(trim($time1));
    $t2 = strtotime(trim($time2));

    if ($t1 === false || $t2 === false) {
        return 9999;
    }

    $m1 = intval(date('H', $t1)) * 60 + intval(date('i', $t1));
    $m2 = intval(date('H', $t2)) * 60 + intval(date('i', $t2));

    $diff = abs($m1 - $m2);
    // রাত ১২টার কাছাকাছি সময়ের জন্য (যেমন 11:55 PM এবং 12:05 AM)
    if ($diff > 720) {
        $diff = 1440 - $diff;
    }
    return $diff;
}

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $my_phone = $_POST['my_phone'] ?? '';
    $current_location = $_POST['current_location'] ?? '';
    $destination = $_POST['destination'] ?? '';
    $travel_time = $_POST['travel_time'] ?? '';
    $search_days = $_POST['search_days'] ?? '';

    if (empty($current_location) || empty($destination) || empty($travel_time) || empty($search_days)) {
        echo json_encode(array("status" => "error", "message" => "All fields are required!"));
        exit();
    }

    $my_phone = $conn->real_escape_string($my_phone);
    $searchDaysArray = array_filter(array_map('trim', explode(',', $search_days)));

    // ইউজার নিজেকে বাদ দিয়ে বাকি সবার রুট আনা
    $sql = "SELECT users.first_name, users.last_name, users.phone, users.blood_group, regular_routes.* 
            FROM regular_routes 
            INNER JOIN users ON regular_routes.phone = users.phone 
            WHERE regular_routes.phone != '$my_phone'";

    $result = $conn->query($sql);
    $partners = array();

    if ($result && $result->num_rows > 0) {
        while ($row = $result->fetch_assoc()) {
            // ১. অন্তত ১টি দিন মিলছে কি না যাচাই করা
            $dbDaysArray = array_filter(array_map('trim', explode(',', $row['days'])));
            $matchedDaysCount = 0;
            foreach ($searchDaysArray as $sDay) {
                foreach ($dbDaysArray as $dDay) {
                    if (strcasecmp($sDay, $dDay) === 0) {
                        $matchedDaysCount++;
                        break;
                    }
                }
            }
            if ($matchedDaysCount === 0) {
                continue; // কোনো দিন না মিললে বাদ
            }

            // ২. সময়ের পার্থক্য যাচাই (সর্বোচ্চ ১৫ মিনিট আগে বা পরে হলে ম্যাচ করবে)
            $timeDiff = getTimeDifferenceMinutes($travel_time, $row['travel_time']);
            if ($timeDiff > 15) {
                continue; // ১৫ মিনিটের বেশি পার্থক্য হলে বাদ
            }

            // ৩. Current Location এবং Destination-এর মিল যাচাই (বানান ভুলসহ)
            $locSim = getLocationSimilarity($current_location, $row['current_location']);
            $destSim = getLocationSimilarity($destination, $row['destination']);

            // অন্তত ৫৫% বানান/উচ্চারণ মিল থাকতে হবে
            if ($locSim < 0.55 || $destSim < 0.55) {
                continue;
            }

            // ৪. মোট Match Percentage (১০০%-এর মধ্যে) হিসাব করা:
            // Current Location = 30%, Destination = 30%, Time = 25%, Days = 15%
            $locScore = $locSim * 30.0;
            $destScore = $destSim * 30.0;
            $timeScore = (1.0 - ($timeDiff / 20.0)) * 25.0; // ০ মিনিট পার্থক্যে পুরো ২৫%, ১৫ মিনিটে ~৬% কমবে
            $dayScore = ($matchedDaysCount / count($searchDaysArray)) * 15.0;

            $totalPercent = round($locScore + $destScore + $timeScore + $dayScore);
            if ($totalPercent > 100) {
                $totalPercent = 100;
            }

            $row['match_percentage'] = $totalPercent;
            $partners[] = $row;
        }
    }

    if (count($partners) > 0) {
        // match_percentage অনুযায়ী বড় থেকে ছোট (১০০% -> ৯০% -> ৭৫%) সাজানো
        usort($partners, function ($a, $b) {
            if ($b['match_percentage'] === $a['match_percentage']) {
                return $b['id'] - $a['id'];
            }
            return $b['match_percentage'] - $a['match_percentage'];
        });

        echo json_encode(array("status" => "success", "data" => $partners));
    } else {
        echo json_encode(array("status" => "empty", "message" => "No matching ride partner found!"));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request!"));
}

$conn->close();
?>