<?php
include 'db.php';

// চেক করা হচ্ছে রিকোয়েস্টটি POST কি না
if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $first_name = $_POST['first_name'];
    $last_name = $_POST['last_name'];
    $phone = $_POST['phone'];
    $password = $_POST['password'];
    $blood_group = $_POST['blood_group'];
    $student_id_image = $_POST['student_id_image'];
    $nid_image = $_POST['nid_image'];

    // ফোন নম্বরটি ডাটাবেজে আগে থেকে আছে কি না তা চেক করা
    $check = "SELECT * FROM users WHERE phone = '$phone'";
    $result = $conn->query($check);

    if ($result->num_rows > 0) {
        // যদি থাকে
        echo json_encode(array("status" => "error", "message" => "Phone number already registered!"));
    } else {
        // যদি না থাকে, তবে নতুন ইউজার ইনসার্ট করা
        $sql = "INSERT INTO users (first_name, last_name, phone, password, blood_group, student_id_image, nid_image) 
                VALUES ('$first_name', '$last_name', '$phone', '$password', '$blood_group', '$student_id_image', '$nid_image')";

        if ($conn->query($sql) === TRUE) {
            echo json_encode(array("status" => "success", "message" => "Registration successful!"));
        } else {
            echo json_encode(array("status" => "error", "message" => $conn->error));
        }
    }
}

$conn->close();
?>