



<?php
include 'db.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $phone = $_POST['phone'] ?? '';
    $first_name = $_POST['first_name'] ?? '';
    $last_name = $_POST['last_name'] ?? '';
    $blood_group = $_POST['blood_group'] ?? '';
    $student_id_image = $_POST['student_id_image'] ?? '';
    $nid_image = $_POST['nid_image'] ?? '';

    if (empty($phone) || empty($first_name) || empty($last_name) || empty($blood_group)) {
        echo json_encode(array("status" => "error", "message" => "Name and Blood Group are required!"));
        exit();
    }

    $phone = $conn->real_escape_string($phone);
    $first_name = $conn->real_escape_string($first_name);
    $last_name = $conn->real_escape_string($last_name);
    $blood_group = $conn->real_escape_string($blood_group);

    // বেসিক তথ্য আপডেট করার কুয়েরি
    $sql = "UPDATE users SET first_name = '$first_name', last_name = '$last_name', blood_group = '$blood_group'";

    // যদি নতুন Student ID ছবি আপলোড করা হয় তবেই সেটি আপডেট হবে
    if (!empty($student_id_image)) {
        $student_id_image = $conn->real_escape_string($student_id_image);
        $sql .= ", student_id_image = '$student_id_image'";
    }

    // যদি নতুন NID ছবি আপলোড করা হয় তবেই সেটি আপডেট হবে
    if (!empty($nid_image)) {
        $nid_image = $conn->real_escape_string($nid_image);
        $sql .= ", nid_image = '$nid_image'";
    }

    $sql .= " WHERE phone = '$phone'";

    if ($conn->query($sql) === TRUE) {
        echo json_encode(array("status" => "success", "message" => "Profile updated successfully!"));
    } else {
        echo json_encode(array("status" => "error", "message" => "Update failed: " . $conn->error));
    }
} else {
    echo json_encode(array("status" => "error", "message" => "Invalid request!"));
}

$conn->close();
?>