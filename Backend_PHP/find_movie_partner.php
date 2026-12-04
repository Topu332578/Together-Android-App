<?php
include 'db.php';

// দুটি মুভির নামের মধ্যে বানান ভুল থাকলেও মিল আছে কি না তা যাচাই করার ফাংশন
function isMovieMatch($searchMovie, $dbMovie) {
    $s1 = strtolower(trim(preg_replace('/[^a-zA-Z0-9\s]/', '', $searchMovie)));
    $s2 = strtolower(trim(preg_replace('/[^a-zA-Z0-9\s]/', '', $dbMovie)));

    if (empty($s1) || empty($s2)) {
        return false;
    }

    // ১. সরাসরি বা আংশিক মিল (যেমন: "Dune" এবং "Dune Part 2")
    if ($s1 === $s2 || strpos($s2, $s1) !== false || strpos($s1, $s2) !== false) {
        return true;
    }

    // ২. ধ্বনিগত মিল / Soundex (যেমন: "Dune" এবং "Done")
    if (soundex($s1) === soundex($s2)) {
        return true;
    }

    // ৩. বানানের সামান্য ভুল / Levenshtein Distance (যেমন: "Odyssey" এবং "Oddysey")
    $distance = levenshtein($s1, $s2);
    $maxLen = max(strlen($s1), strlen($s2));
    if ($maxLen > 3 && $distance <= 3) {
        return true;
    }

    // ৪. শব্দভিত্তিক তুলনা (যেমন: "Done Part 2" vs "Dune Part Two")
    $words1 = explode(' ', $s1);
    $words2 = explode(' ', $s2);
    if (count($words1) > 0 && count($words2) > 0) {
        $firstWord1 = $words1[0];
        $firstWord2 = $words2[0];
        if (strlen($firstWord1) >= 3 && strlen($firstWord2) >= 3) {
            if (soundex($firstWord1) === soundex($firstWord2) || levenshtein($firstWord1, $firstWord2) <= 2) {
                return true;
            }
        }
    }

    // ৫. সামগ্রিক শতকরা মিল (৭০% বা তার বেশি মিললে)
    similar_text($s1, $s2, $percent);
    if ($percent >= 70) {
        return true;
    }

    return false;
}

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $my_phone = $_POST['my_phone'] ?? '';
    $movie_name = $_POST['movie_name'] ?? '';
    $movie_date = $_POST['movie_date'] ?? '';
    $movie_time = $_POST['movie_time'] ?? '';
    $cineplex = $_POST['cineplex'] ?? '';

    if (empty($movie_name) || empty($movie_date)) {
        echo json_encode(array("status" => "error", "message" => "Movie name and date are required!"));
        exit();
    }

    $my_phone = $conn->real_escape_string($my_phone);
    $movie_date = $conn->real_escape_string($movie_date);

    // ওই তারিখের অন্য সব ইউজারের মুভি শিডিউল নিয়ে আসা
    $sql = "SELECT 
                m.id, m.movie_name, m.movie_date, m.movie_time, m.cineplex,
                u.first_name, u.last_name, u.phone, u.blood_group
            FROM movie_schedules m
            INNER JOIN users u ON m.phone = u.phone
            WHERE TRIM(m.movie_date) = TRIM('$movie_date')
              AND m.phone != '$my_phone'";

    $result = $conn->query($sql);
    $partners = array();

    if ($result && $result->num_rows > 0) {
        while ($row = $result->fetch_assoc()) {
            // বানান ভুল থাকলেও মুভির নাম মিলছে কি না চেক করা
            if (isMovieMatch($movie_name, $row['movie_name'])) {
                $score = 2; // Movie Name ও Date মিলেছে

                // Time মিললে +1 পয়েন্ট
                if (!empty($movie_time) && strcasecmp(trim($movie_time), trim($row['movie_time'])) === 0) {
                    $score += 1;
                }

                // Cineplex মিললে +1 পয়েন্ট
                if (!empty($cineplex) && !empty($row['cineplex'])) {
                    $c1 = strtolower(trim($cineplex));
                    $c2 = strtolower(trim($row['cineplex']));
                    if (strpos($c2, $c1) !== false || strpos($c1, $c2) !== false || levenshtein($c1, $c2) <= 2) {
                        $score += 1;
                    }
                }

                $row['match_score'] = $score;
                $partners[] = $row;
            }
        }
    }

    if (count($partners) > 0) {
        // match_score অনুযায়ী বড় থেকে ছোট (4/4 -> 3/4 -> 2/4) সাজানো
        usort($partners, function ($a, $b) {
            if ($b['match_score'] === $a['match_score']) {
                return $b['id'] - $a['id'];
            }
            return $b['match_score'] - $a['match_score'];
        });

        echo json_encode(array("status" => "success", "data" => $partners));
    } else {
        echo json_encode(array("status" => "empty", "message" => "No matching movie partner found for this movie & date!"));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request!"));
}

$conn->close();
?>